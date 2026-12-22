
package com.jobtrack.integration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.hasSize;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.Reminder;
import com.jobtrack.entity.User;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.ReminderRepository;
import com.jobtrack.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ReminderIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JobApplicationRepository jobApplicationRepository;

	@Autowired
	private ReminderRepository reminderRepository;

	private User user;
	private User anotherUser;

	private JobApplication application;
	private JobApplication anotherApplication;

	private static final String BASE_URL = "/api/v1/reminders";

	private static final String REMINDER_DATE = "2027-01-15T10:30:00";

	@BeforeEach
	void setUp() {

		user = createUser("primary");
		anotherUser = createUser("another");

		application = createApplication(user);
		anotherApplication = createApplication(anotherUser);
	}

	// --------------------------------------------------
	// CREATE REMINDER
	// --------------------------------------------------

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void createReminder_ShouldReturnCreated() throws Exception {

		String requestBody = createRequestBody(application.getId(), "Technical Interview", "Prepare Java questions");

		mockMvc.perform(post(BASE_URL + "/user/{userId}", user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists()).andExpect(jsonPath("$.applicationId").value(application.getId()))
				.andExpect(jsonPath("$.title").value("Technical Interview"))
				.andExpect(jsonPath("$.description").value("Prepare Java questions"))
				.andExpect(jsonPath("$.completed").value(false));

		assertTrue(reminderRepository.findByApplicationId(application.getId()).size() == 1);
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void createReminder_WithMissingTitle_ShouldReturnBadRequest() throws Exception {

		String requestBody = """
				{
				    "applicationId": %d,
				    "description": "Prepare for interview",
				    "reminderAt": "%s"
				}
				""".formatted(application.getId(), REMINDER_DATE);

		mockMvc.perform(post(BASE_URL + "/user/{userId}", user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isBadRequest());
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void createReminder_WithMissingApplicationId_ShouldReturnBadRequest() throws Exception {

		String requestBody = """
				{
				    "title": "Technical Interview",
				    "description": "Prepare for interview",
				    "reminderAt": "%s"
				}
				""".formatted(REMINDER_DATE);

		mockMvc.perform(post(BASE_URL + "/user/{userId}", user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isBadRequest());
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void createReminder_WithMissingReminderAt_ShouldReturnBadRequest() throws Exception {

		String requestBody = """
				{
				    "applicationId": %d,
				    "title": "Technical Interview"
				}
				""".formatted(application.getId());

		mockMvc.perform(post(BASE_URL + "/user/{userId}", user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isBadRequest());
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void createReminder_WithAnotherUsersApplication_ShouldReturnNotFound() throws Exception {

		String requestBody = createRequestBody(anotherApplication.getId(), "Unauthorized reminder",
				"Should not be created");

		mockMvc.perform(post(BASE_URL + "/user/{userId}", user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isNotFound());
	}

	// --------------------------------------------------
	// GET REMINDER BY ID
	// --------------------------------------------------

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void getReminderById_ShouldReturnReminder() throws Exception {

		Reminder reminder = createReminder(application, "Technical Interview");

		mockMvc.perform(get(BASE_URL + "/{reminderId}/user/{userId}", reminder.getId(), user.getId()))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(reminder.getId()))
				.andExpect(jsonPath("$.title").value("Technical Interview"))
				.andExpect(jsonPath("$.applicationId").value(application.getId()));
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void getReminderById_WithUnknownId_ShouldReturnNotFound() throws Exception {

		mockMvc.perform(get(BASE_URL + "/{reminderId}/user/{userId}", 999999L, user.getId()))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void getReminderById_WithAnotherUsersReminder_ShouldReturnNotFound() throws Exception {

		Reminder reminder = createReminder(anotherApplication, "Private reminder");

		mockMvc.perform(get(BASE_URL + "/{reminderId}/user/{userId}", reminder.getId(), user.getId()))
				.andExpect(status().isNotFound());
	}

	// --------------------------------------------------
	// GET REMINDERS BY APPLICATION
	// --------------------------------------------------

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void getRemindersByApplication_ShouldReturnReminders() throws Exception {

		createReminder(application, "Technical Interview");
		createReminder(application, "HR Interview");

		mockMvc.perform(get(BASE_URL + "/application/{applicationId}/user/{userId}", application.getId(), user.getId()))
		.andExpect(jsonPath("$", hasSize(2)));
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void getRemindersByApplication_WithAnotherUsersApplication() throws Exception {

		mockMvc.perform(
				get(BASE_URL + "/application/{applicationId}/user/{userId}", anotherApplication.getId(), user.getId()))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void getRemindersByApplication_WhenNoReminders_ShouldReturnEmptyList() throws Exception {

		mockMvc.perform(get(BASE_URL + "/application/{applicationId}/user/{userId}", application.getId(), user.getId()))
		.andExpect(jsonPath("$", hasSize(0)));
	}

	// --------------------------------------------------
	// GET ALL USER REMINDERS
	// --------------------------------------------------

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void getAllUserReminders_ShouldReturnOnlyUsersReminders() throws Exception {

		createReminder(application, "Technical Interview");
		createReminder(application, "HR Interview");

		createReminder(anotherApplication, "Another user's reminder");

		mockMvc.perform(get(BASE_URL + "/user/{userId}", user.getId())).andExpect(status().isOk())
		.andExpect(jsonPath("$", hasSize(2)));
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void getAllUserReminders_WhenNoReminders_ShouldReturnEmptyList() throws Exception {

		mockMvc.perform(get(BASE_URL + "/user/{userId}", user.getId())).andExpect(status().isOk())
		.andExpect(jsonPath("$", hasSize(0)));
	}

	// --------------------------------------------------
	// UPDATE REMINDER
	// --------------------------------------------------

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void updateReminder_ShouldReturnUpdatedReminder() throws Exception {

		Reminder reminder = createReminder(application, "Technical Interview");

		String requestBody = createRequestBody(application.getId(), "Updated Interview",
				"Prepare Spring Boot questions");

		mockMvc.perform(put(BASE_URL + "/{reminderId}/user/{userId}", reminder.getId(), user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(reminder.getId()))
				.andExpect(jsonPath("$.title").value("Updated Interview"))
				.andExpect(jsonPath("$.description").value("Prepare Spring Boot questions"));
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void updateReminder_WithUnknownId_ShouldReturnNotFound() throws Exception {

		String requestBody = createRequestBody(application.getId(), "Updated Interview", "Updated description");

		mockMvc.perform(put(BASE_URL + "/{reminderId}/user/{userId}", 999999L, user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void updateReminder_WithAnotherUsersReminder_ShouldReturnNotFound() throws Exception {

		Reminder reminder = createReminder(anotherApplication, "Private reminder");

		String requestBody = createRequestBody(application.getId(), "Unauthorized update", "Should not update");

		mockMvc.perform(put(BASE_URL + "/{reminderId}/user/{userId}", reminder.getId(), user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void updateReminder_WithAnotherUsersApplication_ShouldReturnNotFound() throws Exception {

		Reminder reminder = createReminder(application, "Technical Interview");

		String requestBody = createRequestBody(anotherApplication.getId(), "Unauthorized application change",
				"Should not update");

		mockMvc.perform(put(BASE_URL + "/{reminderId}/user/{userId}", reminder.getId(), user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(requestBody)).andExpect(status().isNotFound());
	}

	// --------------------------------------------------
	// DELETE REMINDER
	// --------------------------------------------------

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void deleteReminder_ShouldReturnNoContent() throws Exception {

		Reminder reminder = createReminder(application, "Technical Interview");

		mockMvc.perform(delete(BASE_URL + "/{reminderId}/user/{userId}", reminder.getId(), user.getId()).with(csrf()))
				.andExpect(status().isNoContent());

		assertFalse(reminderRepository.existsById(reminder.getId()));
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void deleteReminder_WithUnknownId_ShouldReturnNotFound() throws Exception {

		mockMvc.perform(delete(BASE_URL + "/{reminderId}/user/{userId}", 999999L, user.getId()).with(csrf()))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "test@example.com", roles = "USER")
	void deleteReminder_WithAnotherUsersReminder_ShouldReturnNotFound() throws Exception {

		Reminder reminder = createReminder(anotherApplication, "Private reminder");

		mockMvc.perform(delete(BASE_URL + "/{reminderId}/user/{userId}", reminder.getId(), user.getId()).with(csrf()))
				.andExpect(status().isNotFound());

		assertTrue(reminderRepository.existsById(reminder.getId()));
	}

	// --------------------------------------------------
	// SECURITY
	// --------------------------------------------------

	@Test
	void getAllUserReminders_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

		mockMvc.perform(get(BASE_URL + "/user/{userId}", 1L)).andExpect(status().isUnauthorized());
	}

	@Test
	void createReminder_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

		String requestBody = createRequestBody(1L, "Unauthorized reminder", "Should not be created");

		mockMvc.perform(post(BASE_URL + "/user/{userId}", 1L).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(requestBody)).andExpect(status().isUnauthorized());
	}

	// --------------------------------------------------
	// HELPER METHODS
	// --------------------------------------------------

	private User createUser(String prefix) {

		User testUser = new User();

		testUser.setFullName("Integration Test User");
		testUser.setEmail(prefix + "-" + UUID.randomUUID() + "@example.com");
		testUser.setPassword("encoded-test-password");
		testUser.setRole("USER");
		testUser.setActive(true);

		return userRepository.saveAndFlush(testUser);
	}

	private JobApplication createApplication(User owner) {

		JobApplication testApplication = new JobApplication();

		testApplication.setUser(owner);
		testApplication.setJobTitle("Java Developer");
		testApplication.setJobType("FULL_TIME");
		testApplication.setLocation("Bengaluru");
		testApplication.setStatus("APPLIED");

		return jobApplicationRepository.saveAndFlush(testApplication);
	}

	private Reminder createReminder(JobApplication application, String title) {

		Reminder reminder = new Reminder();

		reminder.setApplication(application);
		reminder.setTitle(title);
		reminder.setDescription("Integration test description");
		reminder.setReminderAt(LocalDateTime.of(2027, 1, 15, 10, 30));
		reminder.setCompleted(false);

		return reminderRepository.saveAndFlush(reminder);
	}

	private String createRequestBody(Long applicationId, String title, String description) {

		return """
				{
				    "applicationId": %d,
				    "title": "%s",
				    "description": "%s",
				    "reminderAt": "%s"
				}
				""".formatted(applicationId, title, description, REMINDER_DATE);
	}
}
