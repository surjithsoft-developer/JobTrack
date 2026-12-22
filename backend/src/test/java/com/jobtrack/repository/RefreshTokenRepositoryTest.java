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
class RefreshTokenRepositoryTest {

	@Autowired
	RefreshTokenRepository repository;
	@Autowired
	UserRepository userRepository;

	private RefreshToken createToken(User user, String hash, LocalDateTime revokedAt) {
		RefreshToken token = new RefreshToken();
		token.setUser(user);
		token.setTokenHash(hash);
		token.setExpiresAt(LocalDateTime.now().plusDays(7));
		token.setRevokedAt(revokedAt);
		return repository.saveAndFlush(token);
	}

	@Test
	void findByTokenHash_ShouldReturnMatchingToken() {
		User user = RepositoryTestData.createUser(userRepository, "refresh1@example.com");
		createToken(user, "refresh-hash-1", null);

		assertThat(repository.findByTokenHash("refresh-hash-1")).isPresent();
		assertThat(repository.findByTokenHash("unknown")).isEmpty();
	}

	@Test
	void findByUserId_ShouldReturnAllUserTokens() {
		User user = RepositoryTestData.createUser(userRepository, "refresh2@example.com");
		createToken(user, "refresh-hash-2", null);
		createToken(user, "refresh-hash-3", LocalDateTime.now());

		assertThat(repository.findByUserId(user.getId())).hasSize(2);
	}

	@Test
	void findByUserIdAndRevokedAtIsNull_ShouldReturnOnlyActiveTokens() {
		User user = RepositoryTestData.createUser(userRepository, "refresh3@example.com");
		createToken(user, "refresh-hash-4", null);
		createToken(user, "refresh-hash-5", LocalDateTime.now());

		assertThat(repository.findByUserIdAndRevokedAtIsNull(user.getId())).hasSize(1);
	}
}