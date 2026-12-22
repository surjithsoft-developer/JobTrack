
package com.jobtrack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.request.InterviewRequestDto;
import com.jobtrack.dto.response.InterviewResponseDto;
import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.service.CustomUserDetailsService;
import com.jobtrack.service.InterviewService;

@WebMvcTest(InterviewController.class)
@Import(SecurityConfig.class)
class InterviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InterviewService interviewService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @MockitoBean
    private UserRepository userRepository;

    private User testUser;

    @BeforeEach
    void setUp() {

        testUser = new User();
        testUser.setId(10L);
        testUser.setEmail("surjith@example.com");

        when(userRepository.findByEmail("surjith@example.com"))
                .thenReturn(Optional.of(testUser));
    }

    @Test
    void createInterview_ShouldReturnCreated() throws Exception {

        InterviewResponseDto response = new InterviewResponseDto();
        response.setId(1L);
        response.setApplicationId(100L);
        response.setJobTitle("Java Developer");
        response.setInterviewType("Technical");
        response.setStatus("SCHEDULED");

        when(interviewService.createInterview(
                eq(10L), any(InterviewRequestDto.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/interviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "applicationId": 100,
                            "interviewType": "Technical",
                            "interviewRound": "Round 1",
                            "scheduledAt": "2026-12-18T10:00:00",
                            "durationMinutes": 60,
                            "interviewerName": "John",
                            "notes": "Prepare Java questions"
                        }
                        """)
                .with(user("surjith@example.com"))
                .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.applicationId").value(100))
                .andExpect(jsonPath("$.interviewType").value("Technical"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        verify(interviewService)
                .createInterview(eq(10L), any(InterviewRequestDto.class));
    }

    @Test
    void getInterviewById_ShouldReturnInterview() throws Exception {

        InterviewResponseDto response = new InterviewResponseDto();
        response.setId(1L);
        response.setApplicationId(100L);
        response.setInterviewType("Technical");
        response.setStatus("SCHEDULED");

        when(interviewService.getInterviewById(1L, 10L))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/interviews/1")
                .with(user("surjith@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.applicationId").value(100))
                .andExpect(jsonPath("$.interviewType").value("Technical"));

        verify(interviewService).getInterviewById(1L, 10L);
    }

    @Test
    void getInterviewsByApplication_ShouldReturnInterviews() throws Exception {

        InterviewResponseDto response = new InterviewResponseDto();
        response.setId(1L);
        response.setApplicationId(100L);
        response.setInterviewType("Technical");

        when(interviewService.getInterviewsByApplication(100L, 10L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/interviews/application/100")
                .with(user("surjith@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].applicationId").value(100));

        verify(interviewService).getInterviewsByApplication(100L, 10L);
    }

    @Test
    void getInterviewsByStatus_ShouldReturnMatchingInterviews() throws Exception {

        InterviewResponseDto response = new InterviewResponseDto();
        response.setId(1L);
        response.setStatus("SCHEDULED");

        when(interviewService.getInterviewsByStatus(10L, "SCHEDULED"))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/interviews/status/SCHEDULED")
                .with(user("surjith@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("SCHEDULED"));

        verify(interviewService).getInterviewsByStatus(10L, "SCHEDULED");
    }

    @Test
    void updateInterview_ShouldReturnUpdatedInterview() throws Exception {

        InterviewResponseDto response = new InterviewResponseDto();
        response.setId(1L);
        response.setApplicationId(100L);
        response.setInterviewType("Technical");
        response.setStatus("SCHEDULED");
        response.setNotes("Interview updated");

        when(interviewService.updateInterview(
                eq(1L), eq(10L), any(InterviewRequestDto.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/interviews/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "applicationId": 100,
                            "interviewType": "Technical",
                            "interviewRound": "Round 1",
                            "scheduledAt": "2026-12-18T10:00:00",
                            "durationMinutes": 60,
                            "interviewerName": "John",
                            "notes": "Interview updated"
                        }
                        """)
                .with(user("surjith@example.com"))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.notes").value("Interview updated"));

        verify(interviewService)
                .updateInterview(eq(1L), eq(10L), any(InterviewRequestDto.class));
    }

    @Test
    void deleteInterview_ShouldReturnNoContent() throws Exception {

        mockMvc.perform(delete("/api/v1/interviews/1")
                .with(user("surjith@example.com"))
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(interviewService).deleteInterview(1L, 10L);
    }
}
