
package com.jobtrack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.request.JobApplicationRequestDto;
import com.jobtrack.dto.response.JobApplicationResponseDto;
import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.service.CustomUserDetailsService;
import com.jobtrack.service.JobApplicationService;

@WebMvcTest(JobApplicationController.class)
@Import(SecurityConfig.class)
class JobApplicationControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private JobApplicationService jobApplicationService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private CustomUserDetailsService userDetailsService;

	@MockitoBean
	private UserRepository userRepository;

	private void mockAuthenticatedUser(Long userId) {
		User user = new User();
		user.setId(userId);

		when(userRepository.findByEmail("surjith@example.com")).thenReturn(Optional.of(user));
	}

	@Test
	void createApplication_ShouldReturnCreated() throws Exception {

		mockAuthenticatedUser(10L);

		JobApplicationResponseDto response = new JobApplicationResponseDto();
		response.setId(1L);
		response.setCompanyId(100L);
		response.setCompanyName("Google");
		response.setJobTitle("Java Developer");
		response.setStatus("APPLIED");
		response.setSalaryMin(new BigDecimal("400000"));
		response.setSalaryMax(new BigDecimal("600000"));

		when(jobApplicationService.createApplication(eq(10L), any(JobApplicationRequestDto.class)))
				.thenReturn(response);

		mockMvc.perform(post("/api/v1/applications/user/10").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "jobTitle": "Java Developer",
				    "companyId": 100,
				    "jobType": "Full-time",
				    "location": "Bengaluru",
				    "jobUrl": "https://example.com/jobs/1",
				    "salaryMin": 400000,
				    "salaryMax": 600000,
				    "status": "APPLIED",
				    "appliedAt": "2026-12-17",
				    "description": "Java developer position"
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.companyId").value(100))
				.andExpect(jsonPath("$.companyName").value("Google"))
				.andExpect(jsonPath("$.jobTitle").value("Java Developer"))
				.andExpect(jsonPath("$.status").value("APPLIED"));

		verify(jobApplicationService).createApplication(eq(10L), any(JobApplicationRequestDto.class));
	}

	@Test
	void getApplicationById_ShouldReturnApplication() throws Exception {

		mockAuthenticatedUser(10L);

		JobApplicationResponseDto response = new JobApplicationResponseDto();
		response.setId(1L);
		response.setCompanyName("Google");
		response.setJobTitle("Java Developer");
		response.setStatus("APPLIED");

		when(jobApplicationService.getApplicationById(1L, 10L)).thenReturn(response);

		mockMvc.perform(get("/api/v1/applications/1/user/10").with(user("surjith@example.com")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.companyName").value("Google"))
				.andExpect(jsonPath("$.jobTitle").value("Java Developer"));

		verify(jobApplicationService).getApplicationById(1L, 10L);
	}

	@Test
	void getAllApplications_ShouldReturnApplications() throws Exception {

		mockAuthenticatedUser(10L);

		JobApplicationResponseDto first = new JobApplicationResponseDto();
		first.setId(1L);
		first.setJobTitle("Java Developer");
		first.setStatus("APPLIED");

		JobApplicationResponseDto second = new JobApplicationResponseDto();
		second.setId(2L);
		second.setJobTitle("Backend Developer");
		second.setStatus("INTERVIEW");

		when(jobApplicationService.getAllApplications(10L)).thenReturn(List.of(first, second));

		mockMvc.perform(get("/api/v1/applications/user/10").with(user("surjith@example.com")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].jobTitle").value("Java Developer"))
				.andExpect(jsonPath("$[1].jobTitle").value("Backend Developer"));

		verify(jobApplicationService).getAllApplications(10L);
	}

	@Test
	void getAllApplications_ShouldReturnEmptyList() throws Exception {

		mockAuthenticatedUser(10L);

		when(jobApplicationService.getAllApplications(10L)).thenReturn(List.of());

		mockMvc.perform(get("/api/v1/applications/user/10").with(user("surjith@example.com")))
				.andExpect(status().isOk()).andExpect(content().json("[]"));

		verify(jobApplicationService).getAllApplications(10L);
	}

	@Test
	void updateApplication_ShouldReturnUpdatedApplication() throws Exception {

		mockAuthenticatedUser(10L);

		JobApplicationResponseDto response = new JobApplicationResponseDto();
		response.setId(1L);
		response.setJobTitle("Senior Java Developer");
		response.setStatus("INTERVIEW");

		when(jobApplicationService.updateApplication(eq(1L), eq(10L), any(JobApplicationRequestDto.class)))
				.thenReturn(response);

		mockMvc.perform(put("/api/v1/applications/1/user/10").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "jobTitle": "Senior Java Developer",
				    "companyId": 100,
				    "jobType": "Full-time",
				    "location": "Bengaluru",
				    "salaryMin": 500000,
				    "salaryMax": 800000,
				    "status": "INTERVIEW",
				    "appliedAt": "2026-12-17"
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.jobTitle").value("Senior Java Developer"))
				.andExpect(jsonPath("$.status").value("INTERVIEW"));

		verify(jobApplicationService).updateApplication(eq(1L), eq(10L), any(JobApplicationRequestDto.class));
	}

	@Test
	void deleteApplication_ShouldReturnNoContent() throws Exception {

		mockAuthenticatedUser(10L);

		mockMvc.perform(delete("/api/v1/applications/1/user/10").with(user("surjith@example.com")).with(csrf()))
				.andExpect(status().isNoContent());

		verify(jobApplicationService).deleteApplication(1L, 10L);
	}
}
