
package com.jobtrack.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.service.CustomUserDetailsService;
import com.jobtrack.service.UserService;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UserService userService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	@Test
	void getMyProfile_ShouldReturnAuthenticatedUserProfile() throws Exception {

		when(userService.getUserProfileByEmail("surjith@example.com")).thenReturn(null);

		mockMvc.perform(get("/api/v1/users/me").with(user("surjith@example.com"))).andExpect(status().isOk());

		verify(userService).getUserProfileByEmail("surjith@example.com");
	}
}
