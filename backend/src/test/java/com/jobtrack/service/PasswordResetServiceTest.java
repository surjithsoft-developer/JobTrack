package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.jobtrack.dto.request.ResetPasswordRequestDto;
import com.jobtrack.entity.PasswordResetToken;
import com.jobtrack.entity.User;
import com.jobtrack.repository.PasswordResetTokenRepository;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.exception.InvalidResetTokenException;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private PasswordResetService passwordResetService;
    
    
    @Test
    void createResetToken_ShouldGenerateAndSaveToken_WhenUserExists() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        String rawToken = passwordResetService.createResetToken("test@example.com");

        assertNotNull(rawToken);
        assertFalse(rawToken.isBlank());

        verify(passwordResetTokenRepository)
                .deleteByUser_IdAndUsedAtIsNull(user.getId());

        verify(passwordResetTokenRepository).save(argThat(token ->
                token.getUser() == user &&
                token.getTokenHash() != null &&
                !token.getTokenHash().equals(rawToken) &&
                token.getExpiresAt().isAfter(LocalDateTime.now())));
    }
    
    @Test
    void createResetToken_ShouldReturnNull_WhenUserDoesNotExist() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        String result = passwordResetService.createResetToken("missing@example.com");

        assertNull(result);

        verifyNoInteractions(passwordResetTokenRepository, emailService);
    }
    
    @Test
    void createResetToken_ShouldSendEmail_WhenUserExists() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        String rawToken = passwordResetService.createResetToken("test@example.com");

        verify(emailService).sendPasswordResetEmail(
                eq("test@example.com"),
                contains(rawToken));
    }
    
    @Test
    void createResetToken_ShouldGenerateUniqueTokens() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        String token1 = passwordResetService.createResetToken("test@example.com");
        String token2 = passwordResetService.createResetToken("test@example.com");

        assertNotEquals(token1, token2);

        verify(passwordResetTokenRepository, times(2)).save(any(PasswordResetToken.class));
    }
    @Test
    void validateResetToken_ShouldReturnToken_WhenTokenIsValid() {
        String rawToken = "valid-reset-token";

        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(LocalDateTime.now().plusMinutes(10));

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        PasswordResetToken result = passwordResetService.validateResetToken(rawToken);

        assertSame(token, result);
    }
    @Test
    void validateResetToken_ShouldThrowException_WhenTokenDoesNotExist() {
        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(InvalidResetTokenException.class,
                () -> passwordResetService.validateResetToken("missing-token"));
    }
    @Test
    void validateResetToken_ShouldThrowException_WhenTokenIsAlreadyUsed() {
        PasswordResetToken token = new PasswordResetToken();
        token.setUsedAt(LocalDateTime.now());
        token.setExpiresAt(LocalDateTime.now().plusMinutes(10));

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(InvalidResetTokenException.class,
                () -> passwordResetService.validateResetToken("used-token"));
    }
    @Test
    void validateResetToken_ShouldThrowException_WhenTokenIsExpired() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(InvalidResetTokenException.class,
                () -> passwordResetService.validateResetToken("expired-token"));
    }
    @Test
    void resetPassword_ShouldUpdatePassword_WhenTokenIsValid() {
        User user = new User();

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusMinutes(10));

        ResetPasswordRequestDto request = new ResetPasswordRequestDto();
        request.setToken("valid-token");
        request.setNewPassword("NewPassword123");

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));
        when(passwordEncoder.encode("NewPassword123"))
                .thenReturn("hashed-password");

        passwordResetService.resetPassword(request);

        assertEquals("hashed-password", user.getPassword());
        assertNotNull(token.getUsedAt());

        verify(userRepository).save(user);
        verify(passwordResetTokenRepository).save(token);
        verify(refreshTokenService).revokeAllRefreshTokens(user);
    }
    @Test
    void resetPassword_ShouldThrowException_WhenTokenIsInvalid() {
        ResetPasswordRequestDto request = new ResetPasswordRequestDto();
        request.setToken("invalid-token");
        request.setNewPassword("NewPassword123");

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(InvalidResetTokenException.class,
                () -> passwordResetService.resetPassword(request));

        verifyNoInteractions(passwordEncoder, refreshTokenService);
        verify(userRepository, never()).save(any(User.class));
    }
    @Test
    void resetPassword_ShouldThrowException_WhenTokenIsExpired() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        ResetPasswordRequestDto request = new ResetPasswordRequestDto();
        request.setToken("expired-token");
        request.setNewPassword("NewPassword123");

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(InvalidResetTokenException.class,
                () -> passwordResetService.resetPassword(request));

        verifyNoInteractions(passwordEncoder, refreshTokenService);
        verify(userRepository, never()).save(any(User.class));
    }
    @Test
    void resetPassword_ShouldThrowException_WhenTokenIsAlreadyUsed() {
        PasswordResetToken token = new PasswordResetToken();
        token.setUsedAt(LocalDateTime.now());
        token.setExpiresAt(LocalDateTime.now().plusMinutes(10));

        ResetPasswordRequestDto request = new ResetPasswordRequestDto();
        request.setToken("used-token");
        request.setNewPassword("NewPassword123");

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(InvalidResetTokenException.class,
                () -> passwordResetService.resetPassword(request));

        verifyNoInteractions(passwordEncoder, refreshTokenService);
        verify(userRepository, never()).save(any(User.class));
    }
    @Test
    void createResetToken_ShouldStoreHashedToken_NotRawToken() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        String rawToken = passwordResetService.createResetToken("test@example.com");

        org.mockito.ArgumentCaptor<PasswordResetToken> captor =
                org.mockito.ArgumentCaptor.forClass(PasswordResetToken.class);

        verify(passwordResetTokenRepository).save(captor.capture());

        assertNotEquals(rawToken, captor.getValue().getTokenHash());
    }
    @Test
    void createResetToken_ShouldGenerateValidSha256Hash() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        passwordResetService.createResetToken("test@example.com");

        org.mockito.ArgumentCaptor<PasswordResetToken> captor =
                org.mockito.ArgumentCaptor.forClass(PasswordResetToken.class);

        verify(passwordResetTokenRepository).save(captor.capture());

        byte[] decodedHash = java.util.Base64.getDecoder()
                .decode(captor.getValue().getTokenHash());

        assertEquals(32, decodedHash.length);
    }
    @Test
    void createResetToken_ShouldSetExpiryTo15Minutes() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        passwordResetService.createResetToken("test@example.com");

        org.mockito.ArgumentCaptor<PasswordResetToken> captor =
                org.mockito.ArgumentCaptor.forClass(PasswordResetToken.class);

        verify(passwordResetTokenRepository).save(captor.capture());

        LocalDateTime expiry = captor.getValue().getExpiresAt();

        assertTrue(expiry.isAfter(LocalDateTime.now().plusMinutes(14)));
        assertTrue(expiry.isBefore(LocalDateTime.now().plusMinutes(16)));
    }
    @Test
    void createResetToken_ShouldGenerateTokenWithExpectedLength() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        String rawToken = passwordResetService.createResetToken("test@example.com");

        assertEquals(86, rawToken.length());
    }
    @Test
    void createResetToken_ShouldDeletePreviousUnusedTokens() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        passwordResetService.createResetToken("test@example.com");

        org.mockito.InOrder inOrder = inOrder(passwordResetTokenRepository);

        inOrder.verify(passwordResetTokenRepository)
                .deleteByUser_IdAndUsedAtIsNull(user.getId());

        inOrder.verify(passwordResetTokenRepository)
                .save(any(PasswordResetToken.class));
    }
    @Test
    void resetPassword_ShouldNotEncodePassword_WhenTokenIsInvalid() {
        ResetPasswordRequestDto request = new ResetPasswordRequestDto();
        request.setToken("invalid-token");
        request.setNewPassword("NewPassword123");

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(InvalidResetTokenException.class,
                () -> passwordResetService.resetPassword(request));

        verify(passwordEncoder, never()).encode(anyString());
    }
    @Test
    void resetPassword_ShouldNotRevokeRefreshTokens_WhenTokenIsInvalid() {
        ResetPasswordRequestDto request = new ResetPasswordRequestDto();
        request.setToken("invalid-token");
        request.setNewPassword("NewPassword123");

        when(passwordResetTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(InvalidResetTokenException.class,
                () -> passwordResetService.resetPassword(request));

        verify(refreshTokenService, never()).revokeAllRefreshTokens(any(User.class));
    }
    @Test
    void createResetToken_ShouldIncludeResetLinkInEmail() {
        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        String rawToken = passwordResetService.createResetToken("test@example.com");

        verify(emailService).sendPasswordResetEmail(
                eq("test@example.com"),
                eq("http://localhost:3000/reset-password?token=" + rawToken));
    }
    
    
}