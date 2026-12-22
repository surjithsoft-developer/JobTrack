package com.jobtrack.controller;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import com.jobtrack.dto.request.ChangePasswordRequestDto;
import com.jobtrack.dto.request.LoginRequestDto;
import com.jobtrack.dto.request.UserRequestDto;
import com.jobtrack.dto.request.ForgotPasswordRequestDto;
import com.jobtrack.dto.request.ResetPasswordRequestDto;

import com.jobtrack.dto.response.AuthResponseDto;
import com.jobtrack.dto.response.UserResponseDto;

import com.jobtrack.service.AuthService;
import com.jobtrack.service.UserService;
import com.jobtrack.service.PasswordResetService;
import com.jobtrack.service.ForgotPasswordRateLimiter;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "jobtrack_refresh";
    private static final long REFRESH_TOKEN_MAX_AGE = 7 * 24 * 60 * 60;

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

    private ResponseCookie createRefreshCookie(String token) {

        return ResponseCookie.from(REFRESH_COOKIE, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/api/v1/auth")
                .maxAge(Duration.ofSeconds(REFRESH_TOKEN_MAX_AGE))
                .sameSite("Lax")
                .build();
    }

    private ResponseCookie clearRefreshCookie() {

        return ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .sameSite("Lax")
                .build();
    }

    private AuthResponseDto accessTokenOnly(AuthResponseDto response) {

        AuthResponseDto result = new AuthResponseDto();
        result.setAccessToken(response.getAccessToken());
        result.setTokenType(response.getTokenType());

        return result;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponseDto> register(
            @Valid @RequestBody UserRequestDto requestDto) {

        UserResponseDto response = userService.registerUser(requestDto);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> login(
            @Valid @RequestBody LoginRequestDto requestDto,
            HttpServletRequest request) {

        String ipAddress = request.getRemoteAddr();

        AuthResponseDto response = authService.login(requestDto, ipAddress);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        createRefreshCookie(response.getRefreshToken()).toString()
                )
                .body(accessTokenOnly(response));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDto> refresh(
            @CookieValue(
                    name = REFRESH_COOKIE,
                    required = false
            ) String refreshToken) {

        if (refreshToken == null || refreshToken.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        AuthResponseDto response = authService.refresh(refreshToken);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        createRefreshCookie(response.getRefreshToken()).toString()
                )
                .body(accessTokenOnly(response));
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @CookieValue(
                    name = REFRESH_COOKIE,
                    required = false
            ) String refreshToken) {

        if (refreshToken != null && !refreshToken.isBlank()) {
            authService.logout(refreshToken);
        }

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        clearRefreshCookie().toString()
                )
                .body("Logged out successfully");
    }

    @PostMapping("/logout-all")
    public ResponseEntity<String> logoutAll(
            Authentication authentication) {

        authService.logoutAll(authentication.getName());

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        clearRefreshCookie().toString()
                )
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

        String ipAddress = request.getRemoteAddr();

        if (!forgotPasswordRateLimiter.isAllowed(ipAddress)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Too many password reset requests. Please try again later.");
        }

        passwordResetService.createResetToken(requestDto.getEmail());

        return ResponseEntity.ok(
                "If the account exists, a password reset link has been sent."
        );
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDto requestDto) {

        passwordResetService.resetPassword(requestDto);

        return ResponseEntity.ok("Password reset successfully");
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken) {

        csrfToken.getToken();

        return ResponseEntity.noContent().build();
    }
}