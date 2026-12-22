
package com.jobtrack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.response.DashboardSummaryResponseDto;
import com.jobtrack.dto.response.UserResponseDto;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.service.CustomUserDetailsService;
import com.jobtrack.service.DashboardService;
import com.jobtrack.service.UserService;

@WebMvcTest(DashboardController.class)
@Import(SecurityConfig.class)
class DashboardControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private DashboardService dashboardService;

	@MockitoBean
	private UserService userService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private CustomUserDetailsService userDetailsService;

	@Test
	void getDashboardSummary_ShouldReturnSummaryForAuthenticatedUser() throws Exception {

		UserResponseDto userResponse = new UserResponseDto();
		userResponse.setId(10L);
		userResponse.setEmail("surjith@example.com");

		DashboardSummaryResponseDto response = new DashboardSummaryResponseDto();

		response.setTotalApplications(20L);
		response.setAppliedCount(8L);
		response.setInterviewCount(5L);
		response.setOfferCount(2L);
		response.setRejectedCount(3L);
		response.setUpcomingInterviews(4L);
		response.setPendingReminders(6L);

		when(userService.getUserProfileByEmail("surjith@example.com")).thenReturn(userResponse);

		when(dashboardService.getDashboardSummary(10L)).thenReturn(response);

		mockMvc.perform(get("/api/v1/dashboard/me").with(user("surjith@example.com"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalApplications").value(20)).andExpect(jsonPath("$.appliedCount").value(8))
				.andExpect(jsonPath("$.interviewCount").value(5)).andExpect(jsonPath("$.offerCount").value(2))
				.andExpect(jsonPath("$.rejectedCount").value(3)).andExpect(jsonPath("$.upcomingInterviews").value(4))
				.andExpect(jsonPath("$.pendingReminders").value(6));

		verify(userService).getUserProfileByEmail("surjith@example.com");
		verify(dashboardService).getDashboardSummary(10L);
	}

	@Test
	void getDashboardSummary_ShouldReturnZeroCounts() throws Exception {

		UserResponseDto userResponse = new UserResponseDto();
		userResponse.setId(10L);

		DashboardSummaryResponseDto response = new DashboardSummaryResponseDto();

		response.setTotalApplications(0L);
		response.setAppliedCount(0L);
		response.setInterviewCount(0L);
		response.setOfferCount(0L);
		response.setRejectedCount(0L);
		response.setUpcomingInterviews(0L);
		response.setPendingReminders(0L);

		when(userService.getUserProfileByEmail("surjith@example.com")).thenReturn(userResponse);

		when(dashboardService.getDashboardSummary(10L)).thenReturn(response);

		mockMvc.perform(get("/api/v1/dashboard/me").with(user("surjith@example.com"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalApplications").value(0))
				.andExpect(jsonPath("$.upcomingInterviews").value(0))
				.andExpect(jsonPath("$.pendingReminders").value(0));

		verify(dashboardService).getDashboardSummary(10L);
	}
}
