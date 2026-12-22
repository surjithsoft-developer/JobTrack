
package com.jobtrack.integration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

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

import com.jobtrack.entity.Interview;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.repository.InterviewRepository;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class InterviewIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private InterviewRepository interviewRepository;

    private User user;
    private User anotherUser;
    private JobApplication application;
    private JobApplication anotherApplication;

    @BeforeEach
    void setUp() {

        user = createUser("test@example.com");
        anotherUser = createUser("another-interview@example.com");

        application = createApplication(user, "Java Developer");
        anotherApplication = createApplication(anotherUser, "Backend Developer");
    }

    // --------------------------------------------------
    // CREATE INTERVIEW
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void createInterview_ShouldReturnCreated() throws Exception {

        String requestBody = interviewRequest(application.getId());

        mockMvc.perform(post("/api/v1/interviews")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.applicationId").value(application.getId()))
                .andExpect(jsonPath("$.jobTitle").value("Java Developer"))
                .andExpect(jsonPath("$.interviewType").value("Technical"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void createInterview_ShouldDefaultToScheduled() throws Exception {

        String requestBody = """
                {
                    "applicationId": %d,
                    "interviewType": "Technical",
                    "interviewRound": "Round 1"
                }
                """.formatted(application.getId());

        mockMvc.perform(post("/api/v1/interviews")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void createInterview_WithMissingApplicationId_ShouldReturnBadRequest() throws Exception {

        String requestBody = """
                {
                    "interviewType": "Technical",
                    "interviewRound": "Round 1"
                }
                """;

        mockMvc.perform(post("/api/v1/interviews")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void createInterview_WithInvalidDuration_ShouldReturnBadRequest() throws Exception {

        String requestBody = """
                {
                    "applicationId": %d,
                    "interviewType": "Technical",
                    "durationMinutes": 0
                }
                """.formatted(application.getId());

        mockMvc.perform(post("/api/v1/interviews")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void createInterview_WithAnotherUsersApplication_ShouldReturnNotFound() throws Exception {

        String requestBody = interviewRequest(anotherApplication.getId());

        mockMvc.perform(post("/api/v1/interviews")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void createInterview_WithUnknownApplication_ShouldReturnNotFound() throws Exception {

        String requestBody = interviewRequest(999999L);

        mockMvc.perform(post("/api/v1/interviews")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound());
    }

    // --------------------------------------------------
    // GET INTERVIEW BY ID
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getInterviewById_ShouldReturnInterview() throws Exception {

        Interview interview = createInterview(application, "SCHEDULED");

        mockMvc.perform(get("/api/v1/interviews/{interviewId}", interview.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(interview.getId()))
                .andExpect(jsonPath("$.applicationId").value(application.getId()))
                .andExpect(jsonPath("$.jobTitle").value("Java Developer"));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getInterviewById_WithUnknownId_ShouldReturnNotFound() throws Exception {

        mockMvc.perform(get("/api/v1/interviews/{interviewId}", 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getInterviewById_WithAnotherUsersInterview_ShouldReturnNotFound() throws Exception {

        Interview interview = createInterview(anotherApplication, "SCHEDULED");

        mockMvc.perform(get("/api/v1/interviews/{interviewId}", interview.getId()))
                .andExpect(status().isNotFound());
    }

    // --------------------------------------------------
    // GET INTERVIEWS BY APPLICATION
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getInterviewsByApplication_ShouldReturnInterviews() throws Exception {

        createInterview(application, "SCHEDULED");
        createInterview(application, "COMPLETED");

        mockMvc.perform(get("/api/v1/interviews/application/{applicationId}", application.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getInterviewsByApplication_WhenNoInterviews_ShouldReturnEmptyList() throws Exception {

        mockMvc.perform(get("/api/v1/interviews/application/{applicationId}", application.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getInterviewsByApplication_WithAnotherUsersApplication_ShouldReturnNotFound() throws Exception {

        mockMvc.perform(get("/api/v1/interviews/application/{applicationId}", anotherApplication.getId()))
                .andExpect(status().isNotFound());
    }

    // --------------------------------------------------
    // GET INTERVIEWS BY STATUS
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getInterviewsByStatus_ShouldReturnMatchingInterviews() throws Exception {

        createInterview(application, "SCHEDULED");
        createInterview(application, "COMPLETED");
        createInterview(application, "SCHEDULED");

        mockMvc.perform(get("/api/v1/interviews/status/{status}", "SCHEDULED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getInterviewsByStatus_WhenNoMatches_ShouldReturnEmptyList() throws Exception {

        createInterview(application, "SCHEDULED");

        mockMvc.perform(get("/api/v1/interviews/status/{status}", "CANCELLED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // --------------------------------------------------
    // UPDATE INTERVIEW
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void updateInterview_ShouldReturnUpdatedInterview() throws Exception {

        Interview interview = createInterview(application, "SCHEDULED");

        String requestBody = """
                {
                    "applicationId": %d,
                    "interviewType": "HR",
                    "interviewRound": "Final Round",
                    "scheduledAt": "2027-01-15T10:30:00",
                    "durationMinutes": 45,
                    "meetingLink": "https://meet.example.com/updated",
                    "location": "Bengaluru",
                    "interviewerName": "Updated Interviewer",
                    "notes": "Updated interview notes"
                }
                """.formatted(application.getId());

        mockMvc.perform(put("/api/v1/interviews/{interviewId}", interview.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interviewType").value("HR"))
                .andExpect(jsonPath("$.interviewRound").value("Final Round"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.durationMinutes").value(45));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void updateInterview_WithUnknownId_ShouldReturnNotFound() throws Exception {

        String requestBody = interviewRequest(application.getId());

        mockMvc.perform(put("/api/v1/interviews/{interviewId}", 999999L)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void updateInterview_WithAnotherUsersInterview_ShouldReturnNotFound() throws Exception {

        Interview interview = createInterview(anotherApplication, "SCHEDULED");

        String requestBody = interviewRequest(application.getId());

        mockMvc.perform(put("/api/v1/interviews/{interviewId}", interview.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void updateInterview_WithAnotherUsersApplication_ShouldReturnNotFound() throws Exception {

        Interview interview = createInterview(application, "SCHEDULED");

        String requestBody = interviewRequest(anotherApplication.getId());

        mockMvc.perform(put("/api/v1/interviews/{interviewId}", interview.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound());
    }

    // --------------------------------------------------
    // DELETE INTERVIEW
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void deleteInterview_ShouldReturnNoContent() throws Exception {

        Interview interview = createInterview(application, "SCHEDULED");

        mockMvc.perform(delete("/api/v1/interviews/{interviewId}", interview.getId())
                .with(csrf()))
                .andExpect(status().isNoContent());

        assertTrue(interviewRepository.findById(interview.getId()).isEmpty());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void deleteInterview_WithUnknownId_ShouldReturnNotFound() throws Exception {

        mockMvc.perform(delete("/api/v1/interviews/{interviewId}", 999999L)
                .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void deleteInterview_WithAnotherUsersInterview_ShouldReturnNotFound() throws Exception {

        Interview interview = createInterview(anotherApplication, "SCHEDULED");

        mockMvc.perform(delete("/api/v1/interviews/{interviewId}", interview.getId())
                .with(csrf()))
                .andExpect(status().isNotFound());

        assertTrue(interviewRepository.findById(interview.getId()).isPresent());
    }

    // --------------------------------------------------
    // SECURITY
    // --------------------------------------------------

    @Test
    void getInterviewById_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

        Interview interview = createInterview(application, "SCHEDULED");

        mockMvc.perform(get("/api/v1/interviews/{interviewId}", interview.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createInterview_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

        String requestBody = interviewRequest(application.getId());

        mockMvc.perform(post("/api/v1/interviews")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isUnauthorized());
    }

    // --------------------------------------------------
    // TEST DATA HELPERS
    // --------------------------------------------------

    private User createUser(String email) {

        User newUser = new User();

        newUser.setFullName("Integration Test User");
        newUser.setEmail(email);
        newUser.setPassword("encoded-test-password");
        newUser.setRole("USER");
        newUser.setActive(true);

        return userRepository.save(newUser);
    }

    private JobApplication createApplication(User owner, String jobTitle) {

        JobApplication jobApplication = new JobApplication();

        jobApplication.setUser(owner);
        jobApplication.setJobTitle(jobTitle);
        jobApplication.setJobType("FULL_TIME");
        jobApplication.setLocation("Bengaluru");
        jobApplication.setStatus("APPLIED");
        jobApplication.setAppliedAt(LocalDate.now());

        return jobApplicationRepository.save(jobApplication);
    }

    private Interview createInterview(JobApplication jobApplication, String status) {

        Interview interview = new Interview();

        interview.setApplication(jobApplication);
        interview.setInterviewType("Technical");
        interview.setInterviewRound("Round 1");
        interview.setScheduledAt(LocalDateTime.of(2027, 1, 15, 10, 0));
        interview.setDurationMinutes(60);
        interview.setMeetingLink("https://meet.example.com/interview");
        interview.setLocation("Bengaluru");
        interview.setInterviewerName("Test Interviewer");
        interview.setStatus(status);
        interview.setNotes("Integration test interview");

        return interviewRepository.save(interview);
    }

    private String interviewRequest(Long applicationId) {

        return """
                {
                    "applicationId": %d,
                    "interviewType": "Technical",
                    "interviewRound": "Round 1",
                    "scheduledAt": "2027-01-15T10:00:00",
                    "durationMinutes": 60,
                    "meetingLink": "https://meet.example.com/interview",
                    "location": "Bengaluru",
                    "interviewerName": "Test Interviewer",
                    "notes": "Integration test interview"
                }
                """.formatted(applicationId);
    }
}
