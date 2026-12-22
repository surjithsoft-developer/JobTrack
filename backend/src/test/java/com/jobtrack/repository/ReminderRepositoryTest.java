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
class ReminderRepositoryTest {

	@Autowired
	ReminderRepository repository;
	@Autowired
	UserRepository userRepository;
	@Autowired
	CompanyRepository companyRepository;
	@Autowired
	JobApplicationRepository applicationRepository;

	private Reminder createReminder(JobApplication app, boolean completed) {
		Reminder reminder = new Reminder();
		reminder.setApplication(app);
		reminder.setTitle("Follow up with recruiter");
		reminder.setDescription("Check application status");
		reminder.setReminderAt(LocalDateTime.now().plusDays(1));
		reminder.setCompleted(completed);
		return repository.saveAndFlush(reminder);
	}

	@Test
	void findByApplicationId_ShouldReturnApplicationReminders() {
		User user = RepositoryTestData.createUser(userRepository, "reminder1@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Reminder Company");
		JobApplication app = RepositoryTestData.createApplication(applicationRepository, user, company,
				"Java Developer", "APPLIED");

		createReminder(app, false);
		createReminder(app, true);

		assertThat(repository.findByApplicationId(app.getId())).hasSize(2);
	}

	@Test
	void findByCompletedFalse_ShouldReturnPendingReminders() {
		User user = RepositoryTestData.createUser(userRepository, "reminder2@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Reminder Company 2");
		JobApplication app = RepositoryTestData.createApplication(applicationRepository, user, company,
				"Java Developer", "APPLIED");

		createReminder(app, false);
		createReminder(app, true);

		assertThat(repository.findByCompletedFalse()).hasSize(1);
	}

	@Test
	void findByCompletedTrue_ShouldReturnCompletedReminders() {
		User user = RepositoryTestData.createUser(userRepository, "reminder3@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Reminder Company 3");
		JobApplication app = RepositoryTestData.createApplication(applicationRepository, user, company,
				"Java Developer", "APPLIED");

		createReminder(app, false);
		createReminder(app, true);

		assertThat(repository.findByCompletedTrue()).hasSize(1);
	}

	@Test
	void countPendingRemindersForUser_ShouldReturnPendingCount() {
		User user = RepositoryTestData.createUser(userRepository, "reminder4@example.com");
		Company company = RepositoryTestData.createCompany(companyRepository, "Reminder Company 4");
		JobApplication app = RepositoryTestData.createApplication(applicationRepository, user, company,
				"Java Developer", "APPLIED");

		createReminder(app, false);
		createReminder(app, false);
		createReminder(app, true);

		long count = repository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(user.getId());

		assertThat(count).isEqualTo(2);
	}
}