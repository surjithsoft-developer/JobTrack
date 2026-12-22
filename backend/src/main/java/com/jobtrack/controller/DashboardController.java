
package com.jobtrack.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.jobtrack.dto.response.DashboardSummaryResponseDto;
import com.jobtrack.dto.response.UserResponseDto;
import com.jobtrack.service.DashboardService;
import com.jobtrack.service.UserService;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

	private final DashboardService dashboardService;
	private final UserService userService;

	public DashboardController(DashboardService dashboardService, UserService userService) {

		this.dashboardService = dashboardService;
		this.userService = userService;
	}

	@GetMapping("/me")
	public ResponseEntity<DashboardSummaryResponseDto> getDashboardSummary(Authentication authentication) {

		UserResponseDto currentUser = userService.getUserProfileByEmail(authentication.getName());

		DashboardSummaryResponseDto response = dashboardService.getDashboardSummary(currentUser.getId());

		return ResponseEntity.ok(response);
	}
}
