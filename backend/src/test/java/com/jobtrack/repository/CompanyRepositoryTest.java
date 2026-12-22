package com.jobtrack.repository;

import com.jobtrack.entity.Company;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = { "spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop" })
@ActiveProfiles("test")
class CompanyRepositoryTest {

	@Autowired
	CompanyRepository repository;

	@Test
	void findByNameContainingIgnoreCase_ShouldFindPartialName() {
		RepositoryTestData.createCompany(repository, "Google India");
		RepositoryTestData.createCompany(repository, "Microsoft India");

		assertThat(repository.findByNameContainingIgnoreCase("google")).hasSize(1);
	}

	@Test
	void existsByNameIgnoreCase_ShouldCheckNameWithoutCaseSensitivity() {
		RepositoryTestData.createCompany(repository, "Amazon");

		assertThat(repository.existsByNameIgnoreCase("amazon")).isTrue();
		assertThat(repository.existsByNameIgnoreCase("unknown")).isFalse();
	}
}