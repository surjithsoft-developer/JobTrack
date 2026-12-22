
package com.jobtrack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.response.ActivityLogResponseDto;
import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.security.JwtService;
import com.jobtrack.service.ActivityLogService;
import com.jobtrack.service.CustomUserDetailsService;

@WebMvcTest(ActivityLogController.class)
@Import(SecurityConfig.class)
class ActivityLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ActivityLogService activityLogService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    private User authenticatedUser;

    @BeforeEach
    void setUp() {
        authenticatedUser = new User();
        authenticatedUser.setId(10L);
        authenticatedUser.setEmail("surjith@example.com");

        when(userRepository.findByEmail("surjith@example.com"))
                .thenReturn(Optional.of(authenticatedUser));
    }

    @Test
    void getUserActivities_ShouldReturnActivities() throws Exception {
        ActivityLogResponseDto response = new ActivityLogResponseDto();
        response.setId(1L);
        response.setUserId(10L);
        response.setAction("JOB_CREATED");
        response.setDescription("Created a job application");

        when(activityLogService.getUserActivities(10L))
                .thenReturn(List.of(response));

        mockMvc.perform(
                get("/api/v1/activity-logs/user/10")
                        .with(user("surjith@example.com"))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].userId").value(10))
                .andExpect(jsonPath("$[0].action").value("JOB_CREATED"))
                .andExpect(jsonPath("$[0].description")
                        .value("Created a job application"));

        verify(activityLogService).getUserActivities(10L);
    }

    @Test
    void getUserActivities_ShouldReturnEmptyList() throws Exception {
        when(activityLogService.getUserActivities(10L))
                .thenReturn(List.of());

        mockMvc.perform(
                get("/api/v1/activity-logs/user/10")
                        .with(user("surjith@example.com"))
        )
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(activityLogService).getUserActivities(10L);
    }

    @Test
    void getUserActivities_ShouldRejectAccessToAnotherUser() throws Exception {
        mockMvc.perform(
                get("/api/v1/activity-logs/user/20")
                        .with(user("surjith@example.com"))
        )
                .andExpect(status().isForbidden());

        verifyNoInteractions(activityLogService);
    }

    @Test
    void getUserActivities_ShouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/activity-logs/user/10"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(activityLogService);
    }
}
