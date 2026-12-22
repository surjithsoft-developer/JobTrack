
package com.jobtrack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.request.ApplicationNoteRequestDto;
import com.jobtrack.dto.response.ApplicationNoteResponseDto;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.service.ApplicationNoteService;
import com.jobtrack.service.CustomUserDetailsService;

@WebMvcTest(ApplicationNoteController.class)
@Import(SecurityConfig.class)
class ApplicationNoteControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ApplicationNoteService noteService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private CustomUserDetailsService userDetailsService;

	// 1. Create note successfully
	@Test
	void createNote_ShouldReturnCreated() throws Exception {

		ApplicationNoteResponseDto response = new ApplicationNoteResponseDto();
		response.setId(1L);
		response.setApplicationId(100L);
		response.setContent("Follow up with recruiter");

		when(noteService.createNote(eq(10L), any(ApplicationNoteRequestDto.class))).thenReturn(response);

		mockMvc.perform(post("/api/v1/notes/user/10").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "applicationId": 100,
				    "content": "Follow up with recruiter"
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.applicationId").value(100))
				.andExpect(jsonPath("$.content").value("Follow up with recruiter"));

		verify(noteService).createNote(eq(10L), any(ApplicationNoteRequestDto.class));
	}

	// 2. Reject missing application ID
	@Test
	void createNote_ShouldReturnBadRequestWhenApplicationIdIsMissing() throws Exception {

		mockMvc.perform(post("/api/v1/notes/user/10").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "content": "Follow up with recruiter"
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isBadRequest());

		verifyNoInteractions(noteService);
	}

	// 3. Reject blank content
	@Test
	void createNote_ShouldReturnBadRequestWhenContentIsBlank() throws Exception {

		mockMvc.perform(post("/api/v1/notes/user/10").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "applicationId": 100,
				    "content": "   "
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isBadRequest());

		verifyNoInteractions(noteService);
	}

	// 4. Get note by ID
	@Test
	void getNoteById_ShouldReturnNote() throws Exception {

		ApplicationNoteResponseDto response = new ApplicationNoteResponseDto();
		response.setId(1L);
		response.setApplicationId(100L);
		response.setContent("Interview preparation");

		when(noteService.getNoteById(1L, 10L)).thenReturn(response);

		mockMvc.perform(get("/api/v1/notes/1/user/10").with(user("surjith@example.com"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.content").value("Interview preparation"));

		verify(noteService).getNoteById(1L, 10L);
	}

	// 5. Get notes by application
	@Test
	void getNotesByApplication_ShouldReturnNotes() throws Exception {

		ApplicationNoteResponseDto response = new ApplicationNoteResponseDto();
		response.setId(1L);
		response.setApplicationId(100L);
		response.setContent("First note");

		when(noteService.getNotesByApplication(100L, 10L)).thenReturn(List.of(response));

		mockMvc.perform(get("/api/v1/notes/application/100/user/10").with(user("surjith@example.com")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].applicationId").value(100));

		verify(noteService).getNotesByApplication(100L, 10L);
	}

	// 6. Get all user notes
	@Test
	void getAllUserNotes_ShouldReturnNotes() throws Exception {

		ApplicationNoteResponseDto response = new ApplicationNoteResponseDto();
		response.setId(2L);
		response.setApplicationId(200L);
		response.setContent("Second note");

		when(noteService.getAllUserNotes(10L)).thenReturn(List.of(response));

		mockMvc.perform(get("/api/v1/notes/user/10").with(user("surjith@example.com"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(2));

		verify(noteService).getAllUserNotes(10L);
	}

	// 7. Update note successfully
	@Test
	void updateNote_ShouldReturnUpdatedNote() throws Exception {

		ApplicationNoteResponseDto response = new ApplicationNoteResponseDto();
		response.setId(1L);
		response.setApplicationId(100L);
		response.setContent("Updated note");

		when(noteService.updateNote(eq(1L), eq(10L), any(ApplicationNoteRequestDto.class))).thenReturn(response);

		mockMvc.perform(put("/api/v1/notes/1/user/10").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "applicationId": 100,
				    "content": "Updated note"
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isOk())
				.andExpect(jsonPath("$.content").value("Updated note"));

		verify(noteService).updateNote(eq(1L), eq(10L), any(ApplicationNoteRequestDto.class));
	}

	// 8. Reject blank content during update
	@Test
	void updateNote_ShouldReturnBadRequestWhenContentIsBlank() throws Exception {

		mockMvc.perform(put("/api/v1/notes/1/user/10").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "applicationId": 100,
				    "content": ""
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isBadRequest());

		verifyNoInteractions(noteService);
	}

	// 9. Delete note successfully
	@Test
	void deleteNote_ShouldReturnNoContent() throws Exception {

		mockMvc.perform(delete("/api/v1/notes/1/user/10").with(user("surjith@example.com")).with(csrf()))
				.andExpect(status().isNoContent());

		verify(noteService).deleteNote(1L, 10L);
	}
}
