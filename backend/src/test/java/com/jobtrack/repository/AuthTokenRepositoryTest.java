package com.jobtrack.repository;

import com.jobtrack.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = { "spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop" })
@ActiveProfiles("test")
class AuthTokenRepositoryTest {

	@Autowired
	AuthTokenRepository repository;
	@Autowired
	UserRepository userRepository;

	private AuthToken createToken(User user, String hash, String type, LocalDateTime revokedAt) {
		AuthToken token = new AuthToken();
		token.setUser(user);
		token.setTokenHash(hash);
		token.setTokenType(type);
		token.setExpiresAt(LocalDateTime.now().plusHours(1));
		token.setRevokedAt(revokedAt);
		return repository.saveAndFlush(token);
	}

	@Test
	void findByTokenHash_ShouldReturnMatchingToken() {
		User user = RepositoryTestData.createUser(userRepository, "auth1@example.com");
		createToken(user, "hash-1", "ACCESS", null);

		assertThat(repository.findByTokenHash("hash-1")).isPresent();
	}

	@Test
	void findByUserId_ShouldReturnAllUserTokens() {
		User user = RepositoryTestData.createUser(userRepository, "auth2@example.com");
		createToken(user, "hash-2", "ACCESS", null);
		createToken(user, "hash-3", "REFRESH", null);

		assertThat(repository.findByUserId(user.getId())).hasSize(2);
	}

	@Test
	void findByUserIdAndRevokedAtIsNull_ShouldReturnOnlyActiveTokens() {
		User user = RepositoryTestData.createUser(userRepository, "auth3@example.com");
		createToken(user, "hash-4", "ACCESS", null);
		createToken(user, "hash-5", "ACCESS", LocalDateTime.now());

		assertThat(repository.findByUserIdAndRevokedAtIsNull(user.getId())).hasSize(1);
	}

	@Test
	void findByTokenType_ShouldReturnMatchingType() {
		User user = RepositoryTestData.createUser(userRepository, "auth4@example.com");
		createToken(user, "hash-6", "ACCESS", null);
		createToken(user, "hash-7", "REFRESH", null);

		assertThat(repository.findByTokenType("ACCESS")).hasSize(1);
	}
}