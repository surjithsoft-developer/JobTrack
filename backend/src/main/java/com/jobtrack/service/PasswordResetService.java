package com.jobtrack.service;

import com.jobtrack.dto.request.ResetPasswordRequestDto;
import com.jobtrack.entity.PasswordResetToken;
import com.jobtrack.entity.User;
import com.jobtrack.exception.InvalidResetTokenException;
import com.jobtrack.repository.PasswordResetTokenRepository;
import com.jobtrack.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final int TOKEN_BYTE_LENGTH = 64;
    private static final int TOKEN_EXPIRY_MINUTES = 15;

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final EmailService emailService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public PasswordResetService(
            PasswordResetTokenRepository passwordResetTokenRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService,
            EmailService emailService) {

        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.emailService = emailService;
    }

    private String generateResetToken() {

        byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];
        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String token) {

        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");

            byte[] hashedBytes = messageDigest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(hashedBytes);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    @Transactional
    public String createResetToken(String email) {

        if (email == null || email.isBlank()) {
            return null;
        }

        String normalizedEmail = email.trim().toLowerCase();

        Optional<User> optionalUser = userRepository.findByEmail(normalizedEmail);

        if (optionalUser.isEmpty()) {
            return null;
        }

        User user = optionalUser.get();

        passwordResetTokenRepository.deleteByUser_IdAndUsedAtIsNull(user.getId());

        String rawToken = generateResetToken();

        PasswordResetToken resetToken = new PasswordResetToken();

        resetToken.setUser(user);
        resetToken.setTokenHash(hashToken(rawToken));
        resetToken.setExpiresAt(
                LocalDateTime.now().plusMinutes(TOKEN_EXPIRY_MINUTES)
        );

        passwordResetTokenRepository.save(resetToken);

        String baseUrl = frontendUrl.replaceAll("/+$", "");

        String resetLink = baseUrl + "/reset-password?token=" + rawToken;

        emailService.sendPasswordResetEmail(user.getEmail(), resetLink);

        return rawToken;
    }

    @Transactional
    public PasswordResetToken validateResetToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidResetTokenException("Invalid reset token");
        }

        String tokenHash = hashToken(rawToken);

        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() ->
                        new InvalidResetTokenException("Invalid reset token")
                );

        if (resetToken.getUsedAt() != null) {
            throw new InvalidResetTokenException(
                    "Reset token has already been used"
            );
        }

        if (resetToken.getExpiresAt() == null
                || !resetToken.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new InvalidResetTokenException(
                    "Reset token has expired"
            );
        }

        return resetToken;
    }

    @Transactional
    public void resetPassword(ResetPasswordRequestDto requestDto) {

        if (requestDto == null) {
            throw new IllegalArgumentException("Invalid password reset request");
        }

        PasswordResetToken resetToken = validateResetToken(
                requestDto.getToken()
        );

        User user = resetToken.getUser();

        user.setPassword(
                passwordEncoder.encode(requestDto.getNewPassword())
        );

        userRepository.save(user);

        resetToken.setUsedAt(LocalDateTime.now());

        passwordResetTokenRepository.save(resetToken);

        refreshTokenService.revokeAllRefreshTokens(user);
    }
}
