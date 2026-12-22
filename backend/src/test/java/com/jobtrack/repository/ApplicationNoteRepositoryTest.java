package com.jobtrack.repository;

import com.jobtrack.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = { "spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop" })
@ActiveProfiles("test")
class ApplicationNoteRepositoryTest {

	@Autowired
	ApplicationNoteRepository noteRepository;
	@Autowired
	JobApplicationRepository applicationRepository;
	@Autowired
	UserRepository userRepository;
	@Autowired
	CompanyRepository companyRepository;

	@Test
	void findByApplicationId_ShouldReturnOnlyMatchingNotes() {
		User user = RepositoryTestData.createUser(userRepository, "note1@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Note Company");

		JobApplication app1 = RepositoryTestData.createApplication(applicationRepository, user, company,
				"Java Developer", "APPLIED");
		JobApplication app2 = RepositoryTestData.createApplication(applicationRepository, user, company,
				"Backend Developer", "APPLIED");

		ApplicationNote note1 = new ApplicationNote();
		note1.setApplication(app1);
		note1.setContent("First note");
		noteRepository.save(note1);

		ApplicationNote note2 = new ApplicationNote();
		note2.setApplication(app2);
		note2.setContent("Second note");
		noteRepository.save(note2);

		assertThat(noteRepository.findByApplicationId(app1.getId())).hasSize(1)
				.allMatch(n -> n.getApplication().getId().equals(app1.getId()));
	}

	@Test
	void findByApplicationUserId_ShouldReturnOnlyUserNotes() {
		User user1 = RepositoryTestData.createUser(userRepository, "note2@example.com");
		User user2 = RepositoryTestData.createUser(userRepository, "note3@example.com");

		Company company = RepositoryTestData.createCompany(companyRepository, "Note Company 2");

		JobApplication app1 = RepositoryTestData.createApplication(applicationRepository, user1, company,
				"Java Developer", "APPLIED");
		JobApplication app2 = RepositoryTestData.createApplication(applicationRepository, user2, company,
				"Python Developer", "APPLIED");

		ApplicationNote note1 = new ApplicationNote();
		note1.setApplication(app1);
		note1.setContent("User one note");
		noteRepository.save(note1);

		ApplicationNote note2 = new ApplicationNote();
		note2.setApplication(app2);
		note2.setContent("User two note");
		noteRepository.save(note2);

		assertThat(noteRepository.findByApplicationUserId(user1.getId())).hasSize(1);
	}
}