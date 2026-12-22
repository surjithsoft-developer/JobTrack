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
class JobApplicationRepositoryTest {

	@Autowired
	JobApplicationRepository repository;
	@Autowired
	UserRepository userRepository;
	@Autowired
	CompanyRepository companyRepository;

	@Test
	void findByUserIdAndDeletedAtIsNull_ShouldReturnOnlyActiveApplications() {
		User user = RepositoryTestData.createUser(userRepository, "job1@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Job Company");

		JobApplication active = RepositoryTestData.createApplication(repository, user, company, "Java Developer",
				"APPLIED");
		JobApplication deleted = RepositoryTestData.createApplication(repository, user, company, "Backend Developer",
				"APPLIED");

		deleted.setDeletedAt(LocalDateTime.now());
		repository.saveAndFlush(deleted);

		assertThat(repository.findByUserIdAndDeletedAtIsNull(user.getId())).hasSize(1).extracting(JobApplication::getId)
				.containsExactly(active.getId());
	}

	@Test
	void findByUserIdAndStatusAndDeletedAtIsNull_ShouldFilterByStatus() {
		User user = RepositoryTestData.createUser(userRepository, "job2@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Job Company 2");

		RepositoryTestData.createApplication(repository, user, company, "Java Developer", "APPLIED");
		RepositoryTestData.createApplication(repository, user, company, "Backend Developer", "INTERVIEW");

		assertThat(repository.findByUserIdAndStatusAndDeletedAtIsNull(user.getId(), "APPLIED")).hasSize(1);
	}

	@Test
	void countByUserIdAndDeletedAtIsNull_ShouldCountOnlyActiveApplications() {
		User user = RepositoryTestData.createUser(userRepository, "job3@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Job Company 3");

		JobApplication app = RepositoryTestData.createApplication(repository, user, company, "Java Developer",
				"APPLIED");

		JobApplication deleted = RepositoryTestData.createApplication(repository, user, company, "Backend Developer",
				"APPLIED");
		deleted.setDeletedAt(LocalDateTime.now());
		repository.saveAndFlush(deleted);

		assertThat(repository.countByUserIdAndDeletedAtIsNull(user.getId())).isEqualTo(1);
	}

	@Test
	void countByUserIdAndStatusAndDeletedAtIsNull_ShouldCountMatchingStatus() {
		User user = RepositoryTestData.createUser(userRepository, "job4@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Job Company 4");

		RepositoryTestData.createApplication(repository, user, company, "Java Developer", "APPLIED");
		RepositoryTestData.createApplication(repository, user, company, "Backend Developer", "INTERVIEW");

		assertThat(repository.countByUserIdAndStatusAndDeletedAtIsNull(user.getId(), "APPLIED")).isEqualTo(1);
	}
}