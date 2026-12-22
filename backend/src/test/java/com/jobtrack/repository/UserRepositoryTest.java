
package com.jobtrack.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository repository;

    @Test
    void findByEmail_ShouldReturnMatchingUser() {
        RepositoryTestData.createUser(repository, "user1@example.com");

        assertThat(repository.findByEmail("user1@example.com")).isPresent();
        assertThat(repository.findByEmail("unknown@example.com")).isEmpty();
    }

    @Test
    void existsByEmail_ShouldCheckEmailExistence() {
        RepositoryTestData.createUser(repository, "user2@example.com");

        assertThat(repository.existsByEmail("user2@example.com")).isTrue();
        assertThat(repository.existsByEmail("unknown@example.com")).isFalse();
    }
}
