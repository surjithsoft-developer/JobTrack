
package com.jobtrack.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import com.fasterxml.jackson.databind.json.JsonMapper;
import com.jobtrack.entity.ApplicationStatusHistory;
import com.jobtrack.entity.Company;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.repository.ApplicationStatusHistoryRepository;
import com.jobtrack.repository.CompanyRepository;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
class JobApplicationIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private CompanyRepository companyRepository;

	@Autowired
	private JobApplicationRepository jobApplicationRepository;

	@Autowired
	private ApplicationStatusHistoryRepository historyRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	private User user;
	private User anotherUser;
	private Company company;

	@BeforeEach
	void setUp() {

		user = createUser();
		anotherUser = createUser();

		company = new Company();
		company.setName("Google");
		company.setWebsite("https://google.com");
		company.setIndustry("Technology");

		company = companyRepository.save(company);
	}

	private User createUser() {

		User newUser = new User();
		newUser.setFullName("Integration Test User");
		newUser.setEmail("integration-" + UUID.randomUUID() + "@test.com");
		newUser.setPassword(passwordEncoder.encode("Password@123"));
		newUser.setRole("USER");
		newUser.setActive(true);

		return userRepository.save(newUser);
	}

	private String validRequest() throws Exception {

		return jsonMapper.writeValueAsString(new RequestData("Java Developer", company.getId(), "FULL_TIME",
				"Bengaluru", "https://example.com/job", new BigDecimal("500000"), new BigDecimal("800000"), "APPLIED",
				"2026-12-18", "Integration test application"));
	}

	private String requestWithoutCompany(String title, String status) throws Exception {

		return jsonMapper
				.writeValueAsString(new RequestData(title, null, "FULL_TIME", "Bengaluru", "https://example.com/job",
						new BigDecimal("400000"), new BigDecimal("600000"), status, "2026-12-18", "Test description"));
	}

	private Long createApplicationDirectly() {

		JobApplication application = new JobApplication();
		application.setUser(user);
		application.setCompany(company);
		application.setJobTitle("Backend Developer");
		application.setJobType("FULL_TIME");
		application.setLocation("Bengaluru");
		application.setStatus("APPLIED");
		application.setSalaryMin(new BigDecimal("400000"));
		application.setSalaryMax(new BigDecimal("600000"));

		return jobApplicationRepository.saveAndFlush(application).getId();
	}

	@Test
	void createApplication_ShouldReturnCreated() throws Exception {

		mockMvc.perform(post("/api/v1/applications/user/" + user.getId()).with(user(user.getEmail()).roles("USER"))
				.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(validRequest()))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.jobTitle").value("Java Developer"))
				.andExpect(jsonPath("$.status").value("APPLIED"))
				.andExpect(jsonPath("$.companyId").value(company.getId()));
	}

	@Test
	void createApplication_WithoutCompany_ShouldReturnCreated() throws Exception {

		mockMvc.perform(post("/api/v1/applications/user/" + user.getId()).with(user(user.getEmail()).roles("USER"))
				.with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(requestWithoutCompany("Spring Developer", "APPLIED"))).andExpect(status().isCreated())
				.andExpect(jsonPath("$.jobTitle").value("Spring Developer"));
	}

	@Test
	void createApplication_WithInvalidRequest_ShouldReturnBadRequest() throws Exception {

		String invalidRequest = """
				{
				    "jobTitle": "",
				    "status": "APPLIED"
				}
				""";

		mockMvc.perform(post("/api/v1/applications/user/" + user.getId()).with(user(user.getEmail()).roles("USER"))
				.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invalidRequest))
				.andExpect(status().isBadRequest());
	}

	@Test
	void getApplicationById_ShouldReturnApplication() throws Exception {

		Long applicationId = createApplicationDirectly();

		mockMvc.perform(get("/api/v1/applications/" + applicationId + "/user/" + user.getId())
				.with(user(user.getEmail()).roles("USER"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(applicationId))
				.andExpect(jsonPath("$.jobTitle").value("Backend Developer"));
	}

	@Test
	void getApplicationById_ForAnotherUser_ShouldReturnNotFound() throws Exception {

		Long applicationId = createApplicationDirectly();

		mockMvc.perform(get("/api/v1/applications/" + applicationId + "/user/" + user.getId())
				.with(user(anotherUser.getEmail()).roles("USER"))).andExpect(status().isForbidden());
	}

	@Test
	void getAllApplications_ShouldReturnUserApplications() throws Exception {

		createApplicationDirectly();

		mockMvc.perform(get("/api/v1/applications/user/" + user.getId()).with(user(user.getEmail()).roles("USER")))
				.andExpect(status().isOk()).andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void getAllApplications_ForAnotherUser_ShouldReturnForbidden() throws Exception {

		mockMvc.perform(
				get("/api/v1/applications/user/" + user.getId()).with(user(anotherUser.getEmail()).roles("USER")))
				.andExpect(status().isForbidden());
	}

	@Test
	void updateApplication_ShouldUpdateAndCreateStatusHistory() throws Exception {

		Long applicationId = createApplicationDirectly();

		mockMvc.perform(put("/api/v1/applications/" + applicationId + "/user/" + user.getId())
				.with(user(user.getEmail()).roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(requestWithoutCompany("Senior Java Developer", "INTERVIEW"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.jobTitle").value("Senior Java Developer"))
				.andExpect(jsonPath("$.status").value("INTERVIEW"));

		var history = historyRepository.findByApplicationIdOrderByChangedAtDesc(applicationId);

		org.assertj.core.api.Assertions.assertThat(history).hasSize(1);

		ApplicationStatusHistory statusHistory = history.get(0);

		org.assertj.core.api.Assertions.assertThat(statusHistory.getOldStatus()).isEqualTo("APPLIED");

		org.assertj.core.api.Assertions.assertThat(statusHistory.getNewStatus()).isEqualTo("INTERVIEW");
	}

	@Test
	void updateApplication_WithInvalidRequest_ShouldReturnBadRequest() throws Exception {

		Long applicationId = createApplicationDirectly();

		String invalidRequest = """
				{
				    "jobTitle": "",
				    "status": "APPLIED"
				}
				""";

		mockMvc.perform(put("/api/v1/applications/" + applicationId + "/user/" + user.getId())
				.with(user(user.getEmail()).roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(invalidRequest)).andExpect(status().isBadRequest());
	}

	@Test
	void updateApplication_ForAnotherUser_ShouldReturnForbidden() throws Exception {

		Long applicationId = createApplicationDirectly();

		mockMvc.perform(put("/api/v1/applications/" + applicationId + "/user/" + user.getId())
				.with(user(anotherUser.getEmail()).roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(requestWithoutCompany("Hacked Application", "APPLIED"))).andExpect(status().isForbidden());
	}

	@Test
	void deleteApplication_ShouldSoftDelete() throws Exception {

		Long applicationId = createApplicationDirectly();

		mockMvc.perform(delete("/api/v1/applications/" + applicationId + "/user/" + user.getId())
				.with(user(user.getEmail()).roles("USER")).with(csrf())).andExpect(status().isNoContent());

		JobApplication deletedApplication = jobApplicationRepository.findById(applicationId).orElseThrow();

		org.assertj.core.api.Assertions.assertThat(deletedApplication.getDeletedAt()).isNotNull();
	}

	@Test
	void getApplicationById_ForDeletedApplication_ShouldReturnNotFound() throws Exception {

		Long applicationId = createApplicationDirectly();

		mockMvc.perform(delete("/api/v1/applications/" + applicationId + "/user/" + user.getId())
				.with(user(user.getEmail()).roles("USER")).with(csrf())).andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/applications/" + applicationId + "/user/" + user.getId())
				.with(user(user.getEmail()).roles("USER"))).andExpect(status().isNotFound());
	}

	@Test
	void getApplicationById_WithUnknownId_ShouldReturnNotFound() throws Exception {

		mockMvc.perform(
				get("/api/v1/applications/999999/user/" + user.getId()).with(user(user.getEmail()).roles("USER")))
				.andExpect(status().isNotFound());
	}

	@Test
	void createApplication_ForAnotherUser_ShouldReturnForbidden() throws Exception {

		mockMvc.perform(
				post("/api/v1/applications/user/" + user.getId()).with(user(anotherUser.getEmail()).roles("USER"))
						.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(validRequest()))
				.andExpect(status().isForbidden());
	}

	private record RequestData(String jobTitle, Long companyId, String jobType, String location, String jobUrl,
			BigDecimal salaryMin, BigDecimal salaryMax, String status, String appliedAt, String description) {
	}
}
