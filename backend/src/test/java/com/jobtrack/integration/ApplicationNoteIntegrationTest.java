
package com.jobtrack.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.entity.ApplicationNote;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.repository.ApplicationNoteRepository;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
class ApplicationNoteIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JobApplicationRepository jobApplicationRepository;

	@Autowired
	private ApplicationNoteRepository noteRepository;

	@Autowired
	private ObjectMapper objectMapper;

	private User user;
	private User anotherUser;

	private JobApplication application;
	private JobApplication anotherApplication;

	@BeforeEach
	void setUp() {

		user = createUser("notes-user@example.com");
		anotherUser = createUser("another-notes-user@example.com");

		application = createApplication(user, "Java Developer");

		anotherApplication = createApplication(anotherUser, "Backend Developer");
	}

	// --------------------------------------------------
	// CREATE NOTE
	// --------------------------------------------------

	@Test
	@WithMockUser
	void createNote_ShouldReturnCreated() throws Exception {

		mockMvc.perform(post("/api/v1/notes/user/" + user.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(noteJson(application.getId(), "Preparing for interview")))

				.andExpect(status().isCreated()).andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.applicationId").value(application.getId()))
				.andExpect(jsonPath("$.content").value("Preparing for interview"));
	}

	@Test
	@WithMockUser
	void createNote_WithEmptyContent_ShouldReturnBadRequest() throws Exception {

		mockMvc.perform(post("/api/v1/notes/user/" + user.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(noteJson(application.getId(), "")))

				.andExpect(status().isBadRequest());
	}

	@Test
	@WithMockUser
	void createNote_WithNullApplicationId_ShouldReturnBadRequest() throws Exception {

		mockMvc.perform(post("/api/v1/notes/user/" + user.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						    "applicationId": null,
						    "content": "Some notes"
						}
						"""))

				.andExpect(status().isBadRequest());
	}

	@Test
	@WithMockUser
	void createNote_WithUnknownApplication_ShouldReturnNotFound() throws Exception {

		mockMvc.perform(post("/api/v1/notes/user/" + user.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(noteJson(999999L, "Some notes")))

				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser
	void createNote_WithAnotherUsersApplication_ShouldReturnNotFound() throws Exception {

		mockMvc.perform(post("/api/v1/notes/user/" + user.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(noteJson(anotherApplication.getId(), "Some notes")))

				.andExpect(status().isNotFound());
	}

	// --------------------------------------------------
	// GET NOTE BY ID
	// --------------------------------------------------

	@Test
	@WithMockUser
	void getNoteById_ShouldReturnNote() throws Exception {

		ApplicationNote note = createNote(application, "Interview preparation");

		mockMvc.perform(get("/api/v1/notes/" + note.getId() + "/user/" + user.getId()))

				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(note.getId()))
				.andExpect(jsonPath("$.content").value("Interview preparation"));
	}

	@Test
	@WithMockUser
	void getNoteById_WithUnknownId_ShouldReturnNotFound() throws Exception {

		mockMvc.perform(get("/api/v1/notes/999999/user/" + user.getId()))

				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser
	void getNoteById_WithAnotherUsersNote_ShouldReturnNotFound() throws Exception {

		ApplicationNote note = createNote(anotherApplication, "Private note");

		mockMvc.perform(get("/api/v1/notes/" + note.getId() + "/user/" + user.getId()))

				.andExpect(status().isNotFound());
	}

	// --------------------------------------------------
	// GET NOTES BY APPLICATION
	// --------------------------------------------------

	@Test
	@WithMockUser
	void getNotesByApplication_ShouldReturnApplicationNotes() throws Exception {

		createNote(application, "First note");
		createNote(application, "Second note");

		mockMvc.perform(get("/api/v1/notes/application/" + application.getId() + "/user/" + user.getId()))

				.andExpect(status().isOk()).andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	@WithMockUser
	void getNotesByApplication_WithNoNotes_ShouldReturnEmptyList() throws Exception {

		mockMvc.perform(get("/api/v1/notes/application/" + application.getId() + "/user/" + user.getId()))

				.andExpect(status().isOk()).andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	@WithMockUser
	void getNotesByApplication_WithAnotherUsersApplication() throws Exception {

		mockMvc.perform(get("/api/v1/notes/application/" + anotherApplication.getId() + "/user/" + user.getId()))

				.andExpect(status().isNotFound());
	}

	// --------------------------------------------------
	// GET ALL USER NOTES
	// --------------------------------------------------

	@Test
	@WithMockUser
	void getAllUserNotes_ShouldReturnOnlyOwnNotes() throws Exception {

		createNote(application, "My first note");
		createNote(application, "My second note");

		createNote(anotherApplication, "Another user's note");

		mockMvc.perform(get("/api/v1/notes/user/" + user.getId()))

				.andExpect(status().isOk()).andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	@WithMockUser
	void getAllUserNotes_ShouldExcludeNotesOfDeletedApplications() throws Exception {

		createNote(application, "Active application note");

		JobApplication deletedApplication = createApplication(user, "Deleted application");

		deletedApplication.setDeletedAt(LocalDateTime.now());

		jobApplicationRepository.saveAndFlush(deletedApplication);

		createNote(deletedApplication, "Deleted application note");

		mockMvc.perform(get("/api/v1/notes/user/" + user.getId()))

				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	@WithMockUser
	void getAllUserNotes_WithNoNotes_ShouldReturnEmptyList() throws Exception {

		mockMvc.perform(get("/api/v1/notes/user/" + user.getId()))

				.andExpect(status().isOk()).andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$.length()").value(0));
	}

	// --------------------------------------------------
	// UPDATE NOTE
	// --------------------------------------------------

	@Test
	@WithMockUser
	void updateNote_ShouldUpdateContent() throws Exception {

		ApplicationNote note = createNote(application, "Old content");

		mockMvc.perform(put("/api/v1/notes/" + note.getId() + "/user/" + user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(noteJson(application.getId(), "Updated content")))

				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(note.getId()))
				.andExpect(jsonPath("$.content").value("Updated content"));
	}

	@Test
	@WithMockUser
	void updateNote_ShouldMoveToAnotherOwnedApplication() throws Exception {

		ApplicationNote note = createNote(application, "Original note");

		JobApplication secondApplication = createApplication(user, "Spring Boot Developer");

		mockMvc.perform(put("/api/v1/notes/" + note.getId() + "/user/" + user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(noteJson(secondApplication.getId(), "Moved note")))

				.andExpect(status().isOk()).andExpect(jsonPath("$.applicationId").value(secondApplication.getId()))
				.andExpect(jsonPath("$.content").value("Moved note"));
	}

	@Test
	@WithMockUser
	void updateNote_WithAnotherUsersNote_ShouldReturnNotFound() throws Exception {

		ApplicationNote note = createNote(anotherApplication, "Private note");

		mockMvc.perform(put("/api/v1/notes/" + note.getId() + "/user/" + user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(noteJson(application.getId(), "Updated")))

				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser
	void updateNote_WithAnotherUsersApplication_ShouldReturnNotFound() throws Exception {

		ApplicationNote note = createNote(application, "Original note");

		mockMvc.perform(put("/api/v1/notes/" + note.getId() + "/user/" + user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(noteJson(anotherApplication.getId(), "Updated")))

				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser
	void updateNote_WithEmptyContent_ShouldReturnBadRequest() throws Exception {

		ApplicationNote note = createNote(application, "Original note");

		mockMvc.perform(put("/api/v1/notes/" + note.getId() + "/user/" + user.getId()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(noteJson(application.getId(), "")))

				.andExpect(status().isBadRequest());
	}

	// --------------------------------------------------
	// DELETE NOTE
	// --------------------------------------------------

	@Test
	@WithMockUser
	void deleteNote_ShouldReturnNoContent() throws Exception {

		ApplicationNote note = createNote(application, "Note to delete");

		mockMvc.perform(delete("/api/v1/notes/" + note.getId() + "/user/" + user.getId()).with(csrf()))

				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/notes/" + note.getId() + "/user/" + user.getId()))

				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser
	void deleteNote_WithUnknownId_ShouldReturnNotFound() throws Exception {

		mockMvc.perform(delete("/api/v1/notes/999999/user/" + user.getId()).with(csrf()))

				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser
	void deleteNote_WithAnotherUsersNote_ShouldReturnNotFound() throws Exception {

		ApplicationNote note = createNote(anotherApplication, "Private note");

		mockMvc.perform(delete("/api/v1/notes/" + note.getId() + "/user/" + user.getId()).with(csrf()))

				.andExpect(status().isNotFound());
	}

	// --------------------------------------------------
	// DELETED APPLICATION ACCESS
	// --------------------------------------------------

	@Test
	@WithMockUser
	void getNoteById_WithDeletedApplication_ShouldReturnNotFound() throws Exception {

		ApplicationNote note = createNote(application, "Old note");

		application.setDeletedAt(LocalDateTime.now());

		jobApplicationRepository.saveAndFlush(application);

		mockMvc.perform(get("/api/v1/notes/" + note.getId() + "/user/" + user.getId()))

				.andExpect(status().isNotFound());
	}

	// --------------------------------------------------
	// AUTHENTICATION
	// --------------------------------------------------

	@Test
	void getAllUserNotes_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

		mockMvc.perform(get("/api/v1/notes/user/" + user.getId()))

				.andExpect(status().isUnauthorized());
	}

	@Test
	void createNote_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

		mockMvc.perform(post("/api/v1/notes/user/" + user.getId()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(noteJson(application.getId(), "Some note")))

				.andExpect(status().isUnauthorized());
	}

	// --------------------------------------------------
	// HELPER METHODS
	// --------------------------------------------------

	private User createUser(String email) {

		User newUser = new User();

		newUser.setFullName("Integration Test User");
		newUser.setEmail(email);
		newUser.setPassword("encoded-test-password");
		newUser.setRole("USER");
		newUser.setActive(true);

		return userRepository.saveAndFlush(newUser);
	}

	private JobApplication createApplication(User owner, String jobTitle) {

		JobApplication newApplication = new JobApplication();

		newApplication.setUser(owner);
		newApplication.setJobTitle(jobTitle);
		newApplication.setJobType("FULL_TIME");
		newApplication.setLocation("Bengaluru");
		newApplication.setStatus("APPLIED");
		newApplication.setAppliedAt(LocalDate.now());

		return jobApplicationRepository.saveAndFlush(newApplication);
	}

	private ApplicationNote createNote(JobApplication application, String content) {

		ApplicationNote note = new ApplicationNote();

		note.setApplication(application);
		note.setContent(content);

		return noteRepository.saveAndFlush(note);
	}

	private String noteJson(Long applicationId, String content) {

		return """
				{
				    "applicationId": %d,
				    "content": "%s"
				}
				""".formatted(applicationId, content);
	}
}
