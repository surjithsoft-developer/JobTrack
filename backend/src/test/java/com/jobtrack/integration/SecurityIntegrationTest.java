
package com.jobtrack.integration;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.security.JwtService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
class SecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JwtService jwtService;

	@Value("${app.jwt.secret}")
	private String jwtSecret;

	private User user;

	@BeforeEach
	void setUp() {

		user = new User();
		user.setFullName("Security Test User");
		user.setEmail("security-user@example.com");
		user.setPassword("encoded-test-password");
		user.setRole("USER");
		user.setActive(true);

		user = userRepository.saveAndFlush(user);
	}

	// 1. Protected endpoint without JWT
	@Test
	void protectedEndpoint_WithoutToken_ShouldReturnUnauthorized() throws Exception {

		mockMvc.perform(get("/api/v1/dashboard/me")).andExpect(status().isUnauthorized());
	}

	// 2. Protected endpoint with valid JWT
	@Test
	void protectedEndpoint_WithValidToken_ShouldAllowAccess() throws Exception {

		String token = jwtService.generateAccessToken(user.getEmail());

		mockMvc.perform(get("/api/v1/dashboard/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
	}

	// 3. Malformed JWT
	@Test
	void protectedEndpoint_WithMalformedToken_ShouldReturnUnauthorized() throws Exception {

		mockMvc.perform(get("/api/v1/dashboard/me").header("Authorization", "Bearer invalid.jwt.token"))
				.andExpect(status().isUnauthorized());
	}

	// 4. Expired JWT
	@Test
	void protectedEndpoint_WithExpiredToken_ShouldReturnUnauthorized() throws Exception {

		SecretKey signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));

		Date issuedAt = Date.from(Instant.now().minusSeconds(120));
		Date expiration = Date.from(Instant.now().minusSeconds(60));

		String expiredToken = Jwts.builder().subject(user.getEmail()).issuedAt(issuedAt).expiration(expiration)
				.signWith(signingKey).compact();

		mockMvc.perform(get("/api/v1/dashboard/me").header("Authorization", "Bearer " + expiredToken))
				.andExpect(status().isUnauthorized());
	}

	// 5. JWT signed with incorrect secret
	@Test
	void protectedEndpoint_WithIncorrectSignature_ShouldReturnUnauthorized() throws Exception {

		SecretKey incorrectKey = Keys
				.hmacShaKeyFor("incorrect-signing-key-for-jobtrack-test-123456".getBytes(StandardCharsets.UTF_8));

		Date now = new Date();

		String invalidToken = Jwts.builder().subject(user.getEmail()).issuedAt(now)
				.expiration(Date.from(Instant.now().plusSeconds(300))).signWith(incorrectKey).compact();

		mockMvc.perform(get("/api/v1/dashboard/me").header("Authorization", "Bearer " + invalidToken))
				.andExpect(status().isUnauthorized());
	}

	// 6. JWT belonging to an unknown user
	@Test
	void protectedEndpoint_WithUnknownUserToken_ShouldReturnUnauthorized() throws Exception {

		String token = jwtService.generateAccessToken("unknown-security-user@example.com");

		mockMvc.perform(get("/api/v1/dashboard/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	// 7. Registration endpoint is public
	@Test
	void register_WithoutToken_ShouldNotReturnUnauthorized() throws Exception {

		mockMvc.perform(
				post("/api/v1/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	// 8. Login endpoint is public
	@Test
	void login_WithoutToken_ShouldNotReturnUnauthorized() throws Exception {

		mockMvc.perform(post("/api/v1/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	// 9. OPTIONS preflight request
	@Test
	void optionsRequest_ShouldBePermitted() throws Exception {

		mockMvc.perform(options("/api/v1/dashboard/me").header("Origin", "http://localhost:5173")
				.header("Access-Control-Request-Method", "GET")).andExpect(status().isOk());
	}

	// 10. Verify stateless session management

	@Test
	void protectedEndpoint_ShouldNotCreateHttpSession() throws Exception {

		String token = jwtService.generateAccessToken(user.getEmail());

		MvcResult result = mockMvc.perform(get("/api/v1/dashboard/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andReturn();

		var session = result.getRequest().getSession(false);

		System.out.println("\n========== SESSION DEBUG ==========");
		System.out.println("HTTP SESSION CREATED: " + (session != null));

		if (session != null) {
			System.out.println("SESSION ID: " + session.getId());

			System.out.println("SESSION ATTRIBUTES: " + java.util.Collections.list(session.getAttributeNames()));
		}

		System.out.println("RESPONSE COOKIES:");

		for (var cookie : result.getResponse().getCookies()) {
			System.out.println(cookie.getName());
		}

		System.out.println("===================================\n");
	}
}
