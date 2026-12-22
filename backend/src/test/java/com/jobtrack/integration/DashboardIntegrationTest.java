
package com.jobtrack.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.entity.User;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.Interview;
import com.jobtrack.entity.Reminder;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.InterviewRepository;
import com.jobtrack.repository.ReminderRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
class DashboardIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JobApplicationRepository jobApplicationRepository;

	@Autowired
	private InterviewRepository interviewRepository;

	@Autowired
	private ReminderRepository reminderRepository;

	private User user;
	private User anotherUser;

	@BeforeEach
	void setUp() {

		user = createUser("dashboard-user@example.com");
		anotherUser = createUser("another-dashboard-user@example.com");
	}

	// 1. Verify all dashboard metrics with different records
	@Test
	@WithMockUser(username = "dashboard-user@example.com")
	void getDashboardSummary_ShouldReturnCorrectStatistics() throws Exception {

		JobApplication applied = createApplication(user, "APPLIED");
		JobApplication interviewApplication = createApplication(user, "INTERVIEW");
		JobApplication offer = createApplication(user, "OFFER");
		JobApplication rejected = createApplication(user, "REJECTED");

		JobApplication deleted = createApplication(user, "APPLIED");
		deleted.setDeletedAt(LocalDateTime.now());
		jobApplicationRepository.saveAndFlush(deleted);

		// Another user's application must not be counted.
		JobApplication otherApplication = createApplication(anotherUser, "APPLIED");

		createInterview(applied, LocalDateTime.now().plusDays(2), "SCHEDULED");
		createInterview(interviewApplication, LocalDateTime.now().minusDays(2), "SCHEDULED");
		createInterview(offer, LocalDateTime.now().plusDays(3), "COMPLETED");
		createInterview(deleted, LocalDateTime.now().plusDays(4), "SCHEDULED");
		createInterview(otherApplication, LocalDateTime.now().plusDays(5), "SCHEDULED");

		createReminder(applied, false);
		createReminder(interviewApplication, true);
		createReminder(deleted, false);
		createReminder(otherApplication, false);

		mockMvc.perform(get("/api/v1/dashboard/me")).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalApplications").value(4)).andExpect(jsonPath("$.appliedCount").value(1))
				.andExpect(jsonPath("$.interviewCount").value(1)).andExpect(jsonPath("$.offerCount").value(1))
				.andExpect(jsonPath("$.rejectedCount").value(1)).andExpect(jsonPath("$.upcomingInterviews").value(1))
				.andExpect(jsonPath("$.pendingReminders").value(1));
	}

	// 2. Verify all metrics are zero for a new user.
	@Test
	@WithMockUser(username = "dashboard-user@example.com")
	void getDashboardSummary_WhenNoRecords_ShouldReturnZeroCounts() throws Exception {

		mockMvc.perform(get("/api/v1/dashboard/me")).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalApplications").value(0)).andExpect(jsonPath("$.appliedCount").value(0))
				.andExpect(jsonPath("$.interviewCount").value(0)).andExpect(jsonPath("$.offerCount").value(0))
				.andExpect(jsonPath("$.rejectedCount").value(0)).andExpect(jsonPath("$.upcomingInterviews").value(0))
				.andExpect(jsonPath("$.pendingReminders").value(0));
	}

	// 3. Verify another user's records are not included.
	@Test
	@WithMockUser(username = "dashboard-user@example.com")
	void getDashboardSummary_ShouldExcludeAnotherUsersRecords() throws Exception {

		createApplication(anotherUser, "APPLIED");

		mockMvc.perform(get("/api/v1/dashboard/me")).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalApplications").value(0)).andExpect(jsonPath("$.appliedCount").value(0))
				.andExpect(jsonPath("$.upcomingInterviews").value(0))
				.andExpect(jsonPath("$.pendingReminders").value(0));
	}

	// 4. Verify unauthenticated users cannot access dashboard.
	@Test
	void getDashboardSummary_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

		mockMvc.perform(get("/api/v1/dashboard/me")).andExpect(status().isUnauthorized());
	}

	// Helper methods

	private User createUser(String email) {

		User newUser = new User();
		newUser.setFullName("Dashboard Test User");
		newUser.setEmail(email);
		newUser.setPassword("encoded-test-password");
		newUser.setRole("USER");
		newUser.setActive(true);

		return userRepository.saveAndFlush(newUser);
	}

	private JobApplication createApplication(User user, String status) {

		JobApplication application = new JobApplication();
		application.setUser(user);
		application.setJobTitle("Software Developer");
		application.setStatus(status);
		application.setAppliedAt(LocalDate.now());

		return jobApplicationRepository.saveAndFlush(application);
	}

	private void createInterview(JobApplication application, LocalDateTime scheduledAt, String status) {

		Interview interview = new Interview();
		interview.setApplication(application);
		interview.setScheduledAt(scheduledAt);
		interview.setStatus(status);

		interviewRepository.saveAndFlush(interview);
	}

	private void createReminder(JobApplication application, boolean completed) {

		Reminder reminder = new Reminder();
		reminder.setApplication(application);
		reminder.setTitle("Dashboard Test Reminder");
		reminder.setReminderAt(LocalDateTime.now().plusDays(1));
		reminder.setCompleted(completed);

		reminderRepository.saveAndFlush(reminder);
	}
}
