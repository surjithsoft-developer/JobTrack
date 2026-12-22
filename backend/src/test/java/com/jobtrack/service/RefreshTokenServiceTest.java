
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jobtrack.entity.RefreshToken;
import com.jobtrack.entity.User;
import com.jobtrack.repository.RefreshTokenRepository;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    @Test
    void createRefreshToken_ShouldGenerateAndSaveToken() {
        User user = new User();
        user.setId(1L);

        String rawToken = refreshTokenService.createRefreshToken(user);

        assertNotNull(rawToken);
        assertFalse(rawToken.isBlank());

        verify(refreshTokenRepository).save(argThat(token ->
                token.getUser() == user
                        && token.getTokenHash() != null
                        && !token.getTokenHash().isBlank()
                        && token.getExpiresAt() != null
                        && token.getExpiresAt().isAfter(LocalDateTime.now())
        ));
    }

    @Test
    void validateRefreshToken_ShouldReturnToken_WhenTokenIsValid() {
        String rawToken = "valid-refresh-token";

        RefreshToken token = new RefreshToken();
        token.setExpiresAt(LocalDateTime.now().plusDays(1));

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        Optional<RefreshToken> result =
                refreshTokenService.validateRefreshToken(rawToken);

        assertTrue(result.isPresent());
        assertSame(token, result.get());

        verify(refreshTokenRepository).findByTokenHashForUpdate(anyString());
    }

    @Test
    void validateRefreshToken_ShouldReturnEmpty_WhenTokenIsNullOrBlank() {
        assertTrue(refreshTokenService.validateRefreshToken(null).isEmpty());
        assertTrue(refreshTokenService.validateRefreshToken("").isEmpty());
        assertTrue(refreshTokenService.validateRefreshToken("   ").isEmpty());

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void validateRefreshToken_ShouldReturnEmpty_WhenTokenDoesNotExist() {
        String rawToken = "unknown-token";

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.empty());

        Optional<RefreshToken> result =
                refreshTokenService.validateRefreshToken(rawToken);

        assertTrue(result.isEmpty());

        verify(refreshTokenRepository).findByTokenHashForUpdate(anyString());
    }

    @Test
    void validateRefreshToken_ShouldReturnEmpty_WhenTokenIsRevoked() {
        RefreshToken token = new RefreshToken();
        token.setExpiresAt(LocalDateTime.now().plusDays(1));
        token.setRevokedAt(LocalDateTime.now());

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        Optional<RefreshToken> result =
                refreshTokenService.validateRefreshToken("revoked-token");

        assertTrue(result.isEmpty());

        verify(refreshTokenRepository).findByTokenHashForUpdate(anyString());
    }

    @Test
    void validateRefreshToken_ShouldReturnEmpty_WhenTokenIsExpired() {
        RefreshToken token = new RefreshToken();
        token.setExpiresAt(LocalDateTime.now().minusDays(1));

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        Optional<RefreshToken> result =
                refreshTokenService.validateRefreshToken("expired-token");

        assertTrue(result.isEmpty());

        verify(refreshTokenRepository).findByTokenHashForUpdate(anyString());
    }

    @Test
    void validateRefreshToken_ShouldReturnEmpty_WhenExpiryIsNull() {
        RefreshToken token = new RefreshToken();
        token.setExpiresAt(null);

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        Optional<RefreshToken> result =
                refreshTokenService.validateRefreshToken("null-expiry-token");

        assertTrue(result.isEmpty());
    }

    @Test
    void revokeRefreshToken_ShouldSetRevokedAt_WhenTokenIsValid() {
        String rawToken = "valid-token";

        RefreshToken token = new RefreshToken();
        token.setExpiresAt(LocalDateTime.now().plusDays(1));

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        refreshTokenService.revokeRefreshToken(rawToken);

        assertNotNull(token.getRevokedAt());
        verify(refreshTokenRepository).save(token);
    }

    @Test
    void revokeRefreshToken_ShouldThrowException_WhenTokenIsInvalid() {
        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> refreshTokenService.revokeRefreshToken("invalid-token"));

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void revokeRefreshToken_ShouldThrowException_WhenTokenIsExpired() {
        RefreshToken token = new RefreshToken();
        token.setExpiresAt(LocalDateTime.now().minusDays(1));

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(IllegalArgumentException.class,
                () -> refreshTokenService.revokeRefreshToken("expired-token"));

        verify(refreshTokenRepository, never()).save(any());
    }

   @Test
void revokeAllRefreshTokens_ShouldRevokeAllActiveTokens() {
    User user = new User();
    user.setId(1L);

    RefreshToken token1 = new RefreshToken();
    RefreshToken token2 = new RefreshToken();

    when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(1L))
            .thenReturn(List.of(token1, token2));

    refreshTokenService.revokeAllRefreshTokens(user);

    assertNotNull(token1.getRevokedAt());
    assertNotNull(token2.getRevokedAt());

    verify(refreshTokenRepository).saveAll(
            argThat(tokens -> {
                int count = 0;
                for (RefreshToken ignored : tokens) {
                    count++;
                }
                return count == 2;
            }));
}

    @Test
    void revokeAllRefreshTokens_ShouldHandleEmptyTokenList() {
        User user = new User();
        user.setId(1L);

        when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(1L))
                .thenReturn(List.of());

        refreshTokenService.revokeAllRefreshTokens(user);

        verify(refreshTokenRepository, never()).saveAll(any());
    }

    @Test
    void createRefreshToken_ShouldGenerateUniqueTokens() {
        User user = new User();
        user.setId(1L);

        String token1 = refreshTokenService.createRefreshToken(user);
        String token2 = refreshTokenService.createRefreshToken(user);

        assertNotEquals(token1, token2);

        verify(refreshTokenRepository, times(2))
                .save(any(RefreshToken.class));
    }

    @Test
    void createRefreshToken_ShouldStoreHashedToken_NotRawToken() {
        User user = new User();
        user.setId(1L);

        String rawToken = refreshTokenService.createRefreshToken(user);

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(RefreshToken.class);

        verify(refreshTokenRepository).save(captor.capture());

        assertNotEquals(rawToken, captor.getValue().getTokenHash());
    }

    @Test
    void createRefreshToken_ShouldGenerateValidSha256Hash() {
        User user = new User();
        user.setId(1L);

        refreshTokenService.createRefreshToken(user);

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(RefreshToken.class);

        verify(refreshTokenRepository).save(captor.capture());

        byte[] decodedHash = Base64.getDecoder()
                .decode(captor.getValue().getTokenHash());

        assertEquals(32, decodedHash.length);
    }

    @Test
    void createRefreshToken_ShouldGenerateTokenWithExpectedLength() {
        User user = new User();
        user.setId(1L);

        String rawToken = refreshTokenService.createRefreshToken(user);

        assertEquals(86, rawToken.length());
    }

    @Test
    void createRefreshToken_ShouldRejectNullUser() {
        assertThrows(IllegalArgumentException.class,
                () -> refreshTokenService.createRefreshToken(null));

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void createRefreshToken_ShouldRejectUserWithoutId() {
        User user = new User();

        assertThrows(IllegalArgumentException.class,
                () -> refreshTokenService.createRefreshToken(user));

        verifyNoInteractions(refreshTokenRepository);
    }
}
