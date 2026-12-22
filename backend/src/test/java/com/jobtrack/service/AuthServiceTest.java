
package com.jobtrack.service;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import com.jobtrack.dto.request.LoginRequestDto;
import com.jobtrack.dto.response.AuthResponseDto;
import com.jobtrack.entity.User;

import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.AuthenticationManager;

import com.jobtrack.security.JwtService;
import com.jobtrack.service.AuthService;
import com.jobtrack.repository.UserRepository;

import org.springframework.security.authentication.BadCredentialsException;
import com.jobtrack.exception.LoginTemporarilyLockedException;
import com.jobtrack.entity.RefreshToken;
import org.mockito.InOrder;
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private LoginAttemptService loginAttemptService;

    @InjectMocks
    private AuthService authService;
    

@Test
void login_ShouldReturnTokens_WhenCredentialsAreValid() {

    // Arrange
    LoginRequestDto request = new LoginRequestDto();
    request.setEmail("TEST@example.com");
    request.setPassword("Password123");

    Authentication authentication =
            new UsernamePasswordAuthenticationToken(
                    "test@example.com",
                    null
            );

    User user = new User();

    when(loginAttemptService.isLocked("test@example.com_127.0.0.1"))
            .thenReturn(false);

    when(authenticationManager.authenticate(any()))
            .thenReturn(authentication);

    when(userRepository.findByEmail("test@example.com"))
            .thenReturn(Optional.of(user));

    when(jwtService.generateAccessToken("test@example.com"))
            .thenReturn("mock-access-token");

    when(refreshTokenService.createRefreshToken(user))
            .thenReturn("mock-refresh-token");

    // Act
    AuthResponseDto response =
            authService.login(request, "127.0.0.1");

    // Assert
    assertNotNull(response);
    assertEquals("mock-access-token", response.getAccessToken());
    assertEquals("mock-refresh-token", response.getRefreshToken());

    verify(loginAttemptService).resetAttempts("test@example.com_127.0.0.1");
}

@Test
void login_ShouldRecordFailedAttempt_WhenCredentialsAreInvalid() {
    LoginRequestDto request = new LoginRequestDto();
    request.setEmail("TEST@example.com");
    request.setPassword("WrongPassword");

    String key = "test@example.com_127.0.0.1";

    when(loginAttemptService.isLocked(key)).thenReturn(false);

    when(authenticationManager.authenticate(any()))
            .thenThrow(new BadCredentialsException("Bad credentials"));

    assertThrows(
            BadCredentialsException.class,
            () -> authService.login(request, "127.0.0.1")
    );

    verify(loginAttemptService).recordFailedAttempt(key);
    verify(loginAttemptService, never()).resetAttempts(key);
}

@Test
void login_ShouldThrowException_WhenAccountIsLocked() {
    LoginRequestDto request = new LoginRequestDto();
    request.setEmail("TEST@example.com");
    request.setPassword("Password123");

    String key = "test@example.com_127.0.0.1";

    when(loginAttemptService.isLocked(key)).thenReturn(true);

    assertThrows(
            LoginTemporarilyLockedException.class,
            () -> authService.login(request, "127.0.0.1")
    );

    verify(authenticationManager, never()).authenticate(any());
    verify(loginAttemptService, never()).recordFailedAttempt(key);
}

@Test
void refresh_ShouldReturnNewTokens_WhenRefreshTokenIsValid() {
    // Arrange
    String oldRefreshToken = "old-refresh-token";

    User user = new User();
    user.setEmail("test@example.com");

    RefreshToken oldToken = new RefreshToken();
    oldToken.setUser(user);

    when(refreshTokenService.validateRefreshToken(oldRefreshToken))
            .thenReturn(Optional.of(oldToken));

    when(jwtService.generateAccessToken("test@example.com"))
            .thenReturn("new-access-token");

    when(refreshTokenService.createRefreshToken(user))
            .thenReturn("new-refresh-token");

    // Act
    AuthResponseDto response = authService.refresh(oldRefreshToken);

    // Assert
    assertNotNull(response);
    assertEquals("new-access-token", response.getAccessToken());
    assertEquals("new-refresh-token", response.getRefreshToken());

    verify(refreshTokenService).revokeRefreshToken(oldRefreshToken);
    verify(refreshTokenService).createRefreshToken(user);
    
    InOrder inOrder = inOrder(refreshTokenService);

    inOrder.verify(refreshTokenService).validateRefreshToken(oldRefreshToken);
    inOrder.verify(refreshTokenService).revokeRefreshToken(oldRefreshToken);
    inOrder.verify(refreshTokenService).createRefreshToken(user);
}

@Test
void refresh_ShouldThrowException_WhenRefreshTokenIsInvalid() {
    String invalidToken = "invalid-refresh-token";

    when(refreshTokenService.validateRefreshToken(invalidToken))
            .thenReturn(Optional.empty());

    assertThrows(
            RuntimeException.class,
            () -> authService.refresh(invalidToken)
    );

    verify(refreshTokenService, never()).revokeRefreshToken(anyString());
    verify(refreshTokenService, never()).createRefreshToken(any());
    verify(jwtService, never()).generateAccessToken(anyString());
    
   
}

@Test
void logout_ShouldRevokeRefreshToken() {
    // Arrange
    String refreshToken = "test-refresh-token";

    // Act
    authService.logout(refreshToken);

    // Assert
    verify(refreshTokenService).revokeRefreshToken(refreshToken);
}

@Test
void logoutAll_ShouldRevokeAllRefreshTokens_ForUser() {
    // Arrange
    String email = "test@example.com";
    User user = new User();

    when(userRepository.findByEmail(email))
            .thenReturn(Optional.of(user));

    // Act
    authService.logoutAll(email);

    // Assert
    verify(userRepository).findByEmail(email);
    verify(refreshTokenService).revokeAllRefreshTokens(user);
}

@Test
void logoutAll_ShouldThrowException_WhenUserDoesNotExist() {
    String email = "unknown@example.com";

    when(userRepository.findByEmail(email))
            .thenReturn(Optional.empty());

    assertThrows(
            RuntimeException.class,
            () -> authService.logoutAll(email)
    );

    verify(refreshTokenService, never()).revokeAllRefreshTokens(any());
}

@Test
void login_ShouldThrowException_WhenAuthenticatedUserIsNotFound() {
    // Arrange
    LoginRequestDto request = new LoginRequestDto();
    request.setEmail("test@example.com");
    request.setPassword("Password123");

    Authentication authentication =
            new UsernamePasswordAuthenticationToken(
                    "test@example.com",
                    null
            );

    String key = "test@example.com_127.0.0.1";

    when(loginAttemptService.isLocked(key)).thenReturn(false);

    when(authenticationManager.authenticate(any()))
            .thenReturn(authentication);

    when(userRepository.findByEmail("test@example.com"))
            .thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(
            RuntimeException.class,
            () -> authService.login(request, "127.0.0.1")
    );

    verify(loginAttemptService).resetAttempts(key);
    verify(jwtService, never()).generateAccessToken(anyString());
    verify(refreshTokenService, never()).createRefreshToken(any());
}

@Test
void login_ShouldNotRecordFailedAttempt_WhenUnexpectedExceptionOccurs() {
    LoginRequestDto request = new LoginRequestDto();
    request.setEmail("test@example.com");
    request.setPassword("Password123");

    String key = "test@example.com_127.0.0.1";

    when(loginAttemptService.isLocked(key)).thenReturn(false);

    when(authenticationManager.authenticate(any()))
            .thenThrow(new IllegalStateException("Authentication service unavailable"));

    assertThrows(
            IllegalStateException.class,
            () -> authService.login(request, "127.0.0.1")
    );

    verify(loginAttemptService, never()).recordFailedAttempt(key);
    verify(loginAttemptService, never()).resetAttempts(key);
}

}
