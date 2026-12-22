
package com.jobtrack.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobtrack.dto.response.AnalyticsResponseDto;
import com.jobtrack.dto.response.UserResponseDto;
import com.jobtrack.service.AnalyticsService;
import com.jobtrack.service.UserService;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final UserService userService;

    public AnalyticsController(
            AnalyticsService analyticsService,
            UserService userService) {
        this.analyticsService = analyticsService;
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<AnalyticsResponseDto> getAnalytics(
            Authentication authentication) {

        UserResponseDto currentUser =
                userService.getUserProfileByEmail(authentication.getName());

        AnalyticsResponseDto response =
                analyticsService.getAnalytics(currentUser.getId());

        return ResponseEntity.ok(response);
    }
}
