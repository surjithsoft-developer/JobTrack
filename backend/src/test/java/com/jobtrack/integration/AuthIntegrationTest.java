
package com.jobtrack.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
class AuthIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	private String generateEmail() {
		return "integration-" + UUID.randomUUID() + "@example.com";
	}

	private String registerUser(String email) throws Exception {

		String request = """
				{
				    "fullName": "Integration User",
				    "email": "%s",
				    "password": "Password@123"
				}
				""".formatted(email);

		mockMvc.perform(
				post("/api/v1/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isCreated());

		return email;
	}

	private MvcResult loginUser(String email) throws Exception {

		String request = """
				{
				    "email": "%s",
				    "password": "Password@123"
				}
				""".formatted(email);

		return mockMvc.perform(
				post("/api/v1/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();
	}

	private String getAccessToken(MvcResult result) throws Exception {

		JsonNode response = jsonMapper.readTree(result.getResponse().getContentAsString());

		return response.get("accessToken").asText();
	}

	private Cookie getRefreshCookie(MvcResult result) {

		String setCookie = result.getResponse().getHeader("Set-Cookie");

		assertThat(setCookie).isNotNull();

		String cookieValue = setCookie.substring(setCookie.indexOf('=') + 1, setCookie.indexOf(';'));

		return new Cookie("jobtrack_refresh", cookieValue);
	}

	// 1. Registration

	@Test
	void registerUser_ShouldCreateUserInDatabase() throws Exception {

		String email = generateEmail();

		registerUser(email);

		User user = userRepository.findByEmail(email).orElseThrow();

		assertThat(user.getId()).isNotNull();
		assertThat(user.getFullName()).isEqualTo("Integration User");
		assertThat(user.getRole()).isEqualTo("USER");
		assertThat(user.getActive()).isTrue();
		assertThat(user.getPassword()).isNotEqualTo("Password@123");
	}

	// 2. Duplicate registration

	@Test
	void registerUser_ShouldRejectDuplicateEmail() throws Exception {

		String email = generateEmail();

		registerUser(email);

		String request = """
				{
				    "fullName": "Another User",
				    "email": "%s",
				    "password": "Password@123"
				}
				""".formatted(email);

		mockMvc.perform(
				post("/api/v1/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isConflict()).andExpect(jsonPath("$.message").exists());
	}

	// 3. Registration validation

	@Test
	void registerUser_ShouldRejectInvalidRequest() throws Exception {

		String request = """
				{
				    "fullName": "",
				    "email": "invalid-email",
				    "password": "123"
				}
				""";

		mockMvc.perform(
				post("/api/v1/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isBadRequest());
	}

	// 4. Successful login

	@Test
	void login_ShouldReturnAccessTokenAndRefreshCookie() throws Exception {

		String email = generateEmail();

		registerUser(email);

		MvcResult result = loginUser(email);

		String accessToken = getAccessToken(result);

		String setCookie = result.getResponse().getHeader("Set-Cookie");

		assertThat(accessToken).isNotBlank();
		assertThat(setCookie).contains("jobtrack_refresh=");
		assertThat(setCookie).contains("HttpOnly");
		assertThat(setCookie).contains("SameSite=Lax");

		JsonNode response = jsonMapper.readTree(result.getResponse().getContentAsString());

		assertThat(response.has("refreshToken")).isFalse();
	}

	// 5. Invalid login

	@Test
	void login_ShouldRejectIncorrectPassword() throws Exception {

		String email = generateEmail();

		registerUser(email);

		String request = """
				{
				    "email": "%s",
				    "password": "WrongPassword@123"
				}
				""".formatted(email);

		mockMvc.perform(
				post("/api/v1/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid email or password"));
	}

	// 6. Protected endpoint without JWT

	@Test
	void getProfile_ShouldRejectUnauthenticatedRequest() throws Exception {

		mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
	}

	// 7. Protected endpoint with valid JWT

	@Test
	void getProfile_ShouldReturnAuthenticatedUser() throws Exception {

		String email = generateEmail();

		registerUser(email);

		MvcResult loginResult = loginUser(email);

		String accessToken = getAccessToken(loginResult);

		mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
	}

	// 8. Refresh token rotation

	@Test
	void refresh_ShouldRotateRefreshToken() throws Exception {

		String email = generateEmail();

		registerUser(email);

		MvcResult loginResult = loginUser(email);

		Cookie oldCookie = getRefreshCookie(loginResult);

		MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()).cookie(oldCookie))
				.andExpect(status().isOk()).andReturn();

		String newAccessToken = getAccessToken(refreshResult);

		Cookie newCookie = getRefreshCookie(refreshResult);

		assertThat(newAccessToken).isNotBlank();
		assertThat(newCookie.getValue()).isNotEqualTo(oldCookie.getValue());

		// Old refresh token must no longer be accepted.

		mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()).cookie(oldCookie))
				.andExpect(status().is5xxServerError());
	}

	// 9. Logout

	@Test
	void logout_ShouldRevokeRefreshToken() throws Exception {

		String email = generateEmail();

		registerUser(email);

		MvcResult loginResult = loginUser(email);

		Cookie refreshCookie = getRefreshCookie(loginResult);

		MvcResult logoutResult = mockMvc.perform(post("/api/v1/auth/logout").with(csrf()).cookie(refreshCookie))
				.andExpect(status().isOk()).andExpect(content().string("Logged out successfully")).andReturn();

		String clearedCookie = logoutResult.getResponse().getHeader("Set-Cookie");

		assertThat(clearedCookie).contains("Max-Age=0");

		// A revoked token must not work again.

		mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()).cookie(refreshCookie))
				.andExpect(status().is5xxServerError());
	}

	// 10. Logout from all devices

	@Test
	void logoutAll_ShouldRevokeAllRefreshTokens() throws Exception {

		String email = generateEmail();

		registerUser(email);

		MvcResult firstLogin = loginUser(email);

		Cookie firstRefreshCookie = getRefreshCookie(firstLogin);

		MvcResult secondLogin = loginUser(email);

		Cookie secondRefreshCookie = getRefreshCookie(secondLogin);

		String accessToken = getAccessToken(secondLogin);

		mockMvc.perform(post("/api/v1/auth/logout-all").with(csrf()).header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk()).andExpect(content().string("Logged out from all devices successfully"));

		mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()).cookie(firstRefreshCookie))
				.andExpect(status().is5xxServerError());

		mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()).cookie(secondRefreshCookie))
				.andExpect(status().is5xxServerError());
	}
}
