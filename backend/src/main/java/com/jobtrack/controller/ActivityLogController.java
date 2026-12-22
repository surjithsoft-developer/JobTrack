
package com.jobtrack.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobtrack.dto.response.ActivityLogResponseDto;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.service.ActivityLogService;

@RestController
@RequestMapping("/api/v1/activity-logs")
public class ActivityLogController {

    private final ActivityLogService activityLogService;
    private final UserRepository userRepository;

    public ActivityLogController(
            ActivityLogService activityLogService,
            UserRepository userRepository) {

        this.activityLogService = activityLogService;
        this.userRepository = userRepository;
    }

    // Dashboard: Get all activities belonging to authenticated user
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ActivityLogResponseDto>> getUserActivities(
            @PathVariable Long userId,
            Authentication authentication) {

        User authenticatedUser = getAuthenticatedUser(authentication);

        validateUserOwnership(userId, authenticatedUser);

        return ResponseEntity.ok(
                activityLogService.getUserActivities(userId));
    }

    // Application Details: Get activities for a specific application
    @GetMapping("/user/{userId}/application/{applicationId}")
    public ResponseEntity<List<ActivityLogResponseDto>> getApplicationActivities(
            @PathVariable Long userId,
            @PathVariable Long applicationId,
            Authentication authentication) {

        User authenticatedUser = getAuthenticatedUser(authentication);

        validateUserOwnership(userId, authenticatedUser);

        return ResponseEntity.ok(
                activityLogService.getApplicationActivities(
                        userId,
                        applicationId));
    }

    private User getAuthenticatedUser(Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "Authentication required");
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    private void validateUserOwnership(
            Long requestedUserId,
            User authenticatedUser) {

        if (!authenticatedUser.getId().equals(requestedUserId)) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "You are not authorized to access these activities");
        }
    }
}
