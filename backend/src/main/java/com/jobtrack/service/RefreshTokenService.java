package com.jobtrack.service;

import com.jobtrack.entity.RefreshToken;
import com.jobtrack.entity.User;
import com.jobtrack.repository.RefreshTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
public class RefreshTokenService {

    private static final int TOKEN_BYTE_LENGTH = 64;
    private static final int REFRESH_TOKEN_EXPIRY_DAYS = 7;

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    private String generateRefreshToken() {
        byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];
        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));

            return Base64.getEncoder().encodeToString(hashedBytes);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    @Transactional
    public String createRefreshToken(User user) {

        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("A valid user is required");
        }

        String rawToken = generateRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hashToken(rawToken));
        refreshToken.setExpiresAt(
                LocalDateTime.now().plusDays(REFRESH_TOKEN_EXPIRY_DAYS)
        );

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    @Transactional
    public Optional<RefreshToken> validateRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }

        String tokenHash = hashToken(rawToken);

        Optional<RefreshToken> optionalToken =
                refreshTokenRepository.findByTokenHashForUpdate(tokenHash);

        if (optionalToken.isEmpty()) {
            return Optional.empty();
        }

        RefreshToken refreshToken = optionalToken.get();

        if (refreshToken.getRevokedAt() != null) {
            return Optional.empty();
        }

        if (refreshToken.getExpiresAt() == null
                || !refreshToken.getExpiresAt().isAfter(LocalDateTime.now())) {
            return Optional.empty();
        }

        return Optional.of(refreshToken);
    }

    @Transactional
    public void revokeRefreshToken(String rawToken) {

        RefreshToken refreshToken = validateRefreshToken(rawToken)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid or expired refresh token")
                );

        refreshToken.setRevokedAt(LocalDateTime.now());

        refreshTokenRepository.save(refreshToken);
    }

    @Transactional
    public void revokeAllRefreshTokens(User user) {

        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("A valid user is required");
        }

        List<RefreshToken> activeTokens =
                refreshTokenRepository.findByUserIdAndRevokedAtIsNull(user.getId());

        if (activeTokens.isEmpty()) {
            return;
        }

        LocalDateTime revokedAt = LocalDateTime.now();

        for (RefreshToken token : activeTokens) {
            token.setRevokedAt(revokedAt);
        }

        refreshTokenRepository.saveAll(activeTokens);
    }
}