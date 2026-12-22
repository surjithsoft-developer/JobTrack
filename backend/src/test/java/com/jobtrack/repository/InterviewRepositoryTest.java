
package com.jobtrack.repository;

import com.jobtrack.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
class InterviewRepositoryTest {

    @Autowired
    private InterviewRepository repository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobApplicationRepository applicationRepository;

    private Interview createInterview(
            JobApplication app,
            String status,
            LocalDateTime scheduledAt) {

        Interview interview = new Interview();
        interview.setApplication(app);
        interview.setInterviewType("TECHNICAL");
        interview.setInterviewRound("Round 1");
        interview.setScheduledAt(scheduledAt);
        interview.setDurationMinutes(60);
        interview.setStatus(status);

        return repository.saveAndFlush(interview);
    }

    @Test
    void findByApplication_IdAndApplication_User_IdAndApplication_DeletedAtIsNull_ShouldReturnApplicationInterviews() {

        User user = RepositoryTestData.createUser(
                userRepository, "interview1@example.com");

        Company company = RepositoryTestData.createCompany(
                companyRepository, "Interview Company");

        JobApplication app = RepositoryTestData.createApplication(
                applicationRepository, user, company,
                "Java Developer", "APPLIED");

        createInterview(app, "SCHEDULED", LocalDateTime.now().plusDays(1));
        createInterview(app, "COMPLETED", LocalDateTime.now().minusDays(1));

        assertThat(
                repository.findByApplication_IdAndApplication_User_IdAndApplication_DeletedAtIsNull(
                        app.getId(), user.getId())
        ).hasSize(2);
    }

    @Test
    void findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus_ShouldFilterByUserAndStatus() {

        User user = RepositoryTestData.createUser(
                userRepository, "interview2@example.com");

        Company company = RepositoryTestData.createCompany(
                companyRepository, "Interview Company 2");

        JobApplication app = RepositoryTestData.createApplication(
                applicationRepository, user, company,
                "Java Developer", "APPLIED");

        createInterview(app, "SCHEDULED", LocalDateTime.now().plusDays(1));
        createInterview(app, "COMPLETED", LocalDateTime.now().minusDays(1));

        assertThat(
                repository.findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(
                        user.getId(), "SCHEDULED")
        ).hasSize(1);
    }

    @Test
    void countUpcomingInterviews_ShouldCountOnlyUpcomingScheduledInterviews() {

        User user = RepositoryTestData.createUser(
                userRepository, "interview3@example.com");

        Company company = RepositoryTestData.createCompany(
                companyRepository, "Interview Company 3");

        JobApplication app = RepositoryTestData.createApplication(
                applicationRepository, user, company,
                "Java Developer", "APPLIED");

        createInterview(app, "SCHEDULED", LocalDateTime.now().plusDays(2));
        createInterview(app, "SCHEDULED", LocalDateTime.now().minusDays(1));
        createInterview(app, "COMPLETED", LocalDateTime.now().plusDays(3));

        long count =
                repository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(
                        user.getId(),
                        LocalDateTime.now(),
                        "SCHEDULED"
                );

        assertThat(count).isEqualTo(1);
    }

    @Test
    void findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus_ShouldNotReturnAnotherUsersInterviews() {

        User user = RepositoryTestData.createUser(
                userRepository, "interview4@example.com");

        User anotherUser = RepositoryTestData.createUser(
                userRepository, "interview5@example.com");

        Company company = RepositoryTestData.createCompany(
                companyRepository, "Interview Company 4");

        JobApplication userApplication = RepositoryTestData.createApplication(
                applicationRepository, user, company,
                "Java Developer", "APPLIED");

        JobApplication anotherApplication = RepositoryTestData.createApplication(
                applicationRepository, anotherUser, company,
                "Backend Developer", "APPLIED");

        createInterview(userApplication, "SCHEDULED", LocalDateTime.now().plusDays(1));
        createInterview(anotherApplication, "SCHEDULED", LocalDateTime.now().plusDays(1));

        assertThat(
                repository.findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(
                        user.getId(), "SCHEDULED")
        ).hasSize(1);
    }
}
