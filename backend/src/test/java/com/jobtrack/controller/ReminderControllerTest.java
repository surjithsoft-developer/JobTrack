
package com.jobtrack.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.request.ReminderRequestDto;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.service.CustomUserDetailsService;
import com.jobtrack.service.ReminderService;

@WebMvcTest(ReminderController.class)
@Import(SecurityConfig.class)
class ReminderControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ReminderService reminderService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	@Test
	void createReminder_ShouldReturnCreated() throws Exception {

		when(reminderService.createReminder(eq(10L), any(ReminderRequestDto.class))).thenReturn(null);

		mockMvc.perform(post("/api/v1/reminders/user/10").with(user("surjith@example.com")).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("""
						{
						    "applicationId": 5,
						    "title": "Prepare for interview",
						    "description": "Review Java questions",
						    "reminderAt": "2026-12-20T10:00:00"
						}
						""")).andExpect(status().isCreated());

		verify(reminderService).createReminder(eq(10L), any(ReminderRequestDto.class));
	}

	@Test
	void getReminderById_ShouldReturnReminder() throws Exception {

		when(reminderService.getReminderById(1L, 10L)).thenReturn(null);

		mockMvc.perform(get("/api/v1/reminders/1/user/10").with(user("surjith@example.com")))
				.andExpect(status().isOk());

		verify(reminderService).getReminderById(1L, 10L);
	}

	@Test
	void getRemindersByApplication_ShouldReturnReminders() throws Exception {

		when(reminderService.getRemindersByApplication(5L, 10L)).thenReturn(Collections.emptyList());

		mockMvc.perform(get("/api/v1/reminders/application/5/user/10").with(user("surjith@example.com")))
				.andExpect(status().isOk()).andExpect(content().json("[]"));

		verify(reminderService).getRemindersByApplication(5L, 10L);
	}

	@Test
	void getAllUserReminders_ShouldReturnReminders() throws Exception {

		when(reminderService.getAllUserReminders(10L)).thenReturn(Collections.emptyList());

		mockMvc.perform(get("/api/v1/reminders/user/10").with(user("surjith@example.com"))).andExpect(status().isOk())
				.andExpect(content().json("[]"));

		verify(reminderService).getAllUserReminders(10L);
	}

	@Test
	void updateReminder_ShouldReturnUpdatedReminder() throws Exception {

		when(reminderService.updateReminder(eq(1L), eq(10L), any(ReminderRequestDto.class))).thenReturn(null);

		mockMvc.perform(put("/api/v1/reminders/1/user/10").with(user("surjith@example.com")).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("""
						{
						    "applicationId": 5,
						    "title": "Prepare for interview",
						    "description": "Review Java questions",
						    "reminderAt": "2026-12-20T10:00:00"
						}
						""")).andExpect(status().isOk());

		verify(reminderService).updateReminder(eq(1L), eq(10L), any(ReminderRequestDto.class));
	}

	@Test
	void deleteReminder_ShouldReturnNoContent() throws Exception {

		mockMvc.perform(delete("/api/v1/reminders/1/user/10").with(user("surjith@example.com")).with(csrf()))
				.andExpect(status().isNoContent());

		verify(reminderService).deleteReminder(1L, 10L);
	}
}
