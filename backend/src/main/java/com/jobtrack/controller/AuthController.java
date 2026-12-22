package com.jobtrack.controller;

import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import com.jobtrack.dto.request.ChangePasswordRequestDto;
import com.jobtrack.dto.request.ForgotPasswordRequestDto;
import com.jobtrack.dto.request.LoginRequestDto;
import com.jobtrack.dto.request.ResetPasswordRequestDto;
import com.jobtrack.dto.request.UserRequestDto;
import com.jobtrack.dto.response.AuthResponseDto;
import com.jobtrack.dto.response.UserResponseDto;
import com.jobtrack.service.AuthService;
import com.jobtrack.service.ForgotPasswordRateLimiter;
import com.jobtrack.service.PasswordResetService;
import com.jobtrack.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "jobtrack_refresh";
    private static final Duration REFRESH_TOKEN_MAX_AGE = Duration.ofDays(7);

    @Value("${app.security.cookie-secure:false}")
    private boolean cookieSecure;

    private final AuthService authService;
    private final UserService userService;
    private final PasswordResetService passwordResetService;
    private final ForgotPasswordRateLimiter forgotPasswordRateLimiter;

    public AuthController(
            AuthService authService,
            UserService userService,
            PasswordResetService passwordResetService,
            ForgotPasswordRateLimiter forgotPasswordRateLimiter) {
        this.authService = authService;
        this.userService = userService;
        this.passwordResetService = passwordResetService;
        this.forgotPasswordRateLimiter = forgotPasswordRateLimiter;
    }

    private ResponseCookie buildRefreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSecure ? "None" : "Lax")
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
    }

    private ResponseEntity<AuthResponseDto> tokenResponse(AuthResponseDto response) {
        AuthResponseDto body = new AuthResponseDto();
        body.setAccessToken(response.getAccessToken());
        body.setTokenType(response.getTokenType());

        ResponseCookie cookie =
                buildRefreshCookie(response.getRefreshToken(), REFRESH_TOKEN_MAX_AGE);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(body);
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponseDto> register(
            @Valid @RequestBody UserRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.registerUser(requestDto));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> login(
            @Valid @RequestBody LoginRequestDto requestDto,
            HttpServletRequest request) {
        return tokenResponse(authService.login(requestDto, request.getRemoteAddr()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDto> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return tokenResponse(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            authService.logout(refreshToken);
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        buildRefreshCookie("", Duration.ZERO).toString())
                .body("Logged out successfully");
    }

    @PostMapping("/logout-all")
    public ResponseEntity<String> logoutAll(Authentication authentication) {
        authService.logoutAll(authentication.getName());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        buildRefreshCookie("", Duration.ZERO).toString())
                .body("Logged out from all devices successfully");
    }

    @PutMapping("/change-password")
    public ResponseEntity<String> changePassword(
            @Valid @RequestBody ChangePasswordRequestDto requestDto,
            Authentication authentication) {
        userService.changePassword(authentication.getName(), requestDto);
        return ResponseEntity.ok("Password changed successfully");
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequestDto requestDto,
            HttpServletRequest request) {
        if (!forgotPasswordRateLimiter.isAllowed(request.getRemoteAddr())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Too many password reset requests. Please try again later.");
        }
        passwordResetService.createResetToken(requestDto.getEmail());
        return ResponseEntity.ok("If the account exists, a password reset link has been sent.");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDto requestDto) {
        passwordResetService.resetPassword(requestDto);
        return ResponseEntity.ok("Password reset successfully");
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {
        return Map.of("token", csrfToken.getToken());
    }
}