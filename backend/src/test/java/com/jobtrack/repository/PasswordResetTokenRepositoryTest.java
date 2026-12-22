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
class PasswordResetTokenRepositoryTest {

	@Autowired
	PasswordResetTokenRepository repository;
	@Autowired
	UserRepository userRepository;

	private PasswordResetToken createToken(User user, String hash, LocalDateTime usedAt) {
		PasswordResetToken token = new PasswordResetToken();
		token.setUser(user);
		token.setTokenHash(hash);
		token.setExpiresAt(LocalDateTime.now().plusMinutes(15));
		token.setUsedAt(usedAt);
		return repository.saveAndFlush(token);
	}

	@Test
	void findByTokenHash_ShouldReturnMatchingToken() {
		User user = RepositoryTestData.createUser(userRepository, "reset1@example.com");
		createToken(user, "reset-hash-1", null);

		assertThat(repository.findByTokenHash("reset-hash-1")).isPresent();
		assertThat(repository.findByTokenHash("unknown")).isEmpty();
	}

	@Test
	void deleteByUserIdAndUsedAtIsNull_ShouldDeleteOnlyUnusedTokens() {
		User user = RepositoryTestData.createUser(userRepository, "reset2@example.com");

		createToken(user, "unused-hash", null);
		createToken(user, "used-hash", LocalDateTime.now());

		repository.deleteByUser_IdAndUsedAtIsNull(user.getId());
		repository.flush();

		assertThat(repository.findByTokenHash("unused-hash")).isEmpty();
		assertThat(repository.findByTokenHash("used-hash")).isPresent();
	}
}