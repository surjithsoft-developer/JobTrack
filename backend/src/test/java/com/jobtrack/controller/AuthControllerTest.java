
package com.jobtrack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.response.AuthResponseDto;
import com.jobtrack.dto.response.UserResponseDto;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.service.AuthService;
import com.jobtrack.service.CustomUserDetailsService;
import com.jobtrack.service.ForgotPasswordRateLimiter;
import com.jobtrack.service.PasswordResetService;
import com.jobtrack.service.UserService;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private ForgotPasswordRateLimiter forgotPasswordRateLimiter;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @Test
    void register_ShouldReturnCreated() throws Exception {

        UserResponseDto response = new UserResponseDto();
        response.setId(1L);
        response.setFullName("Surjith");
        response.setEmail("surjith@example.com");
        response.setRole("USER");
        response.setActive(true);

        when(userService.registerUser(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "Surjith",
                            "email": "surjith@example.com",
                            "password": "Password@123"
                        }
                        """)
                .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Surjith"))
                .andExpect(jsonPath("$.email").value("surjith@example.com"));

        verify(userService).registerUser(any());
    }

    @Test
    void register_ShouldReturnBadRequestForInvalidRequest() throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "",
                            "email": "invalid-email",
                            "password": "123"
                        }
                        """)
                .with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void login_ShouldReturnAccessTokenAndRefreshCookie() throws Exception {

        when(authService.login(any(), anyString()))
                .thenReturn(new AuthResponseDto("access-token-123", "refresh-token-123"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "surjith@example.com",
                            "password": "Password@123"
                        }
                        """)
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr("192.168.1.10");
                    return request;
                }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token-123"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("jobtrack_refresh=refresh-token-123")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("SameSite=Lax")));

        verify(authService).login(any(), eq("192.168.1.10"));
    }

    @Test
    void login_ShouldReturnBadRequestForInvalidCredentialsRequest() throws Exception {

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "invalid-email",
                            "password": ""
                        }
                        """)
                .with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void refresh_ShouldReturnUnauthorizedWhenCookieIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(authService);
    }

    @Test
    void refresh_ShouldReturnNewAccessTokenAndRefreshCookie() throws Exception {

        when(authService.refresh("old-refresh-token"))
                .thenReturn(new AuthResponseDto("new-access-token", "new-refresh-token"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                .cookie(new Cookie("jobtrack_refresh", "old-refresh-token"))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access-token"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("jobtrack_refresh=new-refresh-token")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("HttpOnly")));

        verify(authService).refresh("old-refresh-token");
    }

    @Test
    void logout_ShouldRevokeRefreshTokenAndClearCookie() throws Exception {

        mockMvc.perform(post("/api/v1/auth/logout")
                .cookie(new Cookie("jobtrack_refresh", "refresh-token"))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("Logged out successfully"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("Max-Age=0")));

        verify(authService).logout("refresh-token");
    }

    @Test
    void logout_ShouldNotCallServiceWhenCookieIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/auth/logout").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("Logged out successfully"));

        verify(authService, never()).logout(anyString());
    }

    @Test
    void logoutAll_ShouldRevokeAllSessionsForAuthenticatedUser() throws Exception {

        mockMvc.perform(post("/api/v1/auth/logout-all")
                .with(user("surjith@example.com"))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("Logged out from all devices successfully"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("Max-Age=0")));

        verify(authService).logoutAll("surjith@example.com");
    }

    @Test
    void changePassword_ShouldReturnSuccess() throws Exception {

        mockMvc.perform(put("/api/v1/auth/change-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "currentPassword": "OldPassword@123",
                            "newPassword": "NewPassword@123"
                        }
                        """)
                .with(user("surjith@example.com"))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("Password changed successfully"));

        verify(userService).changePassword(eq("surjith@example.com"), any());
    }

    @Test
    void changePassword_ShouldReturnBadRequestForInvalidRequest() throws Exception {

        mockMvc.perform(put("/api/v1/auth/change-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "currentPassword": "",
                            "newPassword": "123"
                        }
                        """)
                .with(user("surjith@example.com"))
                .with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void forgotPassword_ShouldReturnGenericSuccessMessage() throws Exception {

        when(forgotPasswordRateLimiter.isAllowed("192.168.1.10")).thenReturn(true);

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "surjith@example.com"
                        }
                        """)
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr("192.168.1.10");
                    return request;
                }))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "If the account exists, a password reset link has been sent."));

        verify(forgotPasswordRateLimiter).isAllowed("192.168.1.10");
        verify(passwordResetService).createResetToken("surjith@example.com");
    }

    @Test
    void forgotPassword_ShouldReturnTooManyRequestsWhenRateLimited() throws Exception {

        when(forgotPasswordRateLimiter.isAllowed("192.168.1.10")).thenReturn(false);

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "surjith@example.com"
                        }
                        """)
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr("192.168.1.10");
                    return request;
                }))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().string(
                        "Too many password reset requests. Please try again later."));

        verify(forgotPasswordRateLimiter).isAllowed("192.168.1.10");
        verifyNoInteractions(passwordResetService);
    }

    @Test
    void forgotPassword_ShouldReturnBadRequestForInvalidEmail() throws Exception {

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "invalid-email"
                        }
                        """)
                .with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(forgotPasswordRateLimiter, passwordResetService);
    }

    @Test
    void resetPassword_ShouldReturnSuccess() throws Exception {

        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "token": "valid-reset-token",
                            "newPassword": "NewPassword@123"
                        }
                        """)
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("Password reset successfully"));

        verify(passwordResetService).resetPassword(any());
    }

    @Test
    void resetPassword_ShouldReturnBadRequestForInvalidRequest() throws Exception {

        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "token": "",
                            "newPassword": "123"
                        }
                        """)
                .with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(passwordResetService);
    }

    @Test
    void csrf_ShouldReturnToken() throws Exception {

        mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
