
package com.jobtrack.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.entity.ActivityLog;
import com.jobtrack.entity.User;
import com.jobtrack.repository.ActivityLogRepository;
import com.jobtrack.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
class ActivityLogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    private User user;
    private User anotherUser;

    @BeforeEach
    void setUp() {
        user = createUser("activity-user@example.com");
        anotherUser = createUser("another-activity-user@example.com");
    }

    @Test
    void getUserActivities_ShouldReturnActivities() throws Exception {
        createActivity(user, "LOGIN", "User logged in");
        createActivity(user, "PROFILE_UPDATE", "Profile updated");

        mockMvc.perform(
                get("/api/v1/activity-logs/user/" + user.getId())
                        .with(user(user.getEmail()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].userId").value(user.getId()));
    }

    @Test
    void getUserActivities_ShouldReturnOnlyOwnActivities() throws Exception {
        createActivity(user, "LOGIN", "My activity");
        createActivity(anotherUser, "LOGIN", "Another user's activity");

        mockMvc.perform(
                get("/api/v1/activity-logs/user/" + user.getId())
                        .with(user(user.getEmail()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description").value("My activity"));
    }

    @Test
    void getUserActivities_WithNoActivities_ShouldReturnEmptyList() throws Exception {
        mockMvc.perform(
                get("/api/v1/activity-logs/user/" + user.getId())
                        .with(user(user.getEmail()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getUserActivities_ShouldRejectAccessToAnotherUser() throws Exception {
        mockMvc.perform(
                get("/api/v1/activity-logs/user/" + anotherUser.getId())
                        .with(user(user.getEmail()))
        )
                .andExpect(status().isForbidden());
    }

    @Test
    void getUserActivities_WithoutAuthentication() throws Exception {
        mockMvc.perform(
                get("/api/v1/activity-logs/user/" + user.getId())
        )
                .andExpect(status().isUnauthorized());
    }

    private User createUser(String email) {
        User newUser = new User();

        newUser.setFullName("Integration Test User");
        newUser.setEmail(email);
        newUser.setPassword("encoded-test-password");
        newUser.setRole("USER");
        newUser.setActive(true);

        return userRepository.saveAndFlush(newUser);
    }

    private ActivityLog createActivity(
            User owner,
            String action,
            String description
    ) {
        ActivityLog activity = new ActivityLog();

        activity.setUser(owner);
        activity.setAction(action);
        activity.setDescription(description);

        return activityLogRepository.saveAndFlush(activity);
    }
}
