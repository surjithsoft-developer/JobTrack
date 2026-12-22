
package com.jobtrack.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
class UserIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private User createUser(String email) {

		User user = new User();

		user.setFullName("Test User");
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode("Password123!"));
		user.setRole("USER");
		user.setActive(true);

		return userRepository.saveAndFlush(user);
	}

	@Test
	@WithMockUser(username = "profile@example.com")
	void getMyProfile_WithAuthenticatedUser_ShouldReturnProfile() throws Exception {

		createUser("profile@example.com");

		mockMvc.perform(get("/api/v1/users/me").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isOk())
				.andExpect(jsonPath("$.fullName").value("Test User"))
				.andExpect(jsonPath("$.email").value("profile@example.com")).andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.active").value(true)).andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.createdAt").exists());
	}

	@Test
	@WithMockUser(username = "profile@example.com")
	void getMyProfile_ShouldNotExposePassword() throws Exception {

		createUser("profile@example.com");

		mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isOk())
				.andExpect(jsonPath("$.password").doesNotExist());
	}

	@Test
	@WithMockUser(username = "missing@example.com")
	void getMyProfile_WithUnknownUser_ShouldReturnNotFound() throws Exception {

		mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isNotFound());
	}

	@Test
	void getMyProfile_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

		mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
	}
}
