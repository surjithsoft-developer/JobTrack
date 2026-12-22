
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
class ApplicationStatusHistoryRepositoryTest {

    @Autowired
    ApplicationStatusHistoryRepository historyRepository;

    @Autowired
    JobApplicationRepository applicationRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    CompanyRepository companyRepository;

    @Test
    void findByApplicationIdOrderByChangedAtDesc_ShouldReturnNewestFirst() {

        User user = RepositoryTestData.createUser(
                userRepository, "history1@example.com"
        );

        Company company = RepositoryTestData.createCompany(
                companyRepository, "History Company"
        );

        JobApplication app = RepositoryTestData.createApplication(
                applicationRepository,
                user,
                company,
                "Java Developer",
                "APPLIED"
        );

        LocalDateTime now = LocalDateTime.now();

        ApplicationStatusHistory oldHistory = new ApplicationStatusHistory();
        oldHistory.setApplication(app);
        oldHistory.setOldStatus("APPLIED");
        oldHistory.setNewStatus("INTERVIEW");
        oldHistory.setChangedByUser(user);
        oldHistory.setChangedAt(now.minusMinutes(1));

        historyRepository.saveAndFlush(oldHistory);

        ApplicationStatusHistory newHistory = new ApplicationStatusHistory();
        newHistory.setApplication(app);
        newHistory.setOldStatus("INTERVIEW");
        newHistory.setNewStatus("OFFER");
        newHistory.setChangedByUser(user);
        newHistory.setChangedAt(now);

        historyRepository.saveAndFlush(newHistory);

        var results = historyRepository
                .findByApplicationIdOrderByChangedAtDesc(app.getId());

        assertThat(results).hasSize(2);

        assertThat(results.get(0).getNewStatus()).isEqualTo("OFFER");
        assertThat(results.get(1).getNewStatus()).isEqualTo("INTERVIEW");

        assertThat(results.get(0).getChangedAt())
                .isAfter(results.get(1).getChangedAt());
    }

    @Test
    void findByChangedByUserId_ShouldReturnUserHistory() {

        User user = RepositoryTestData.createUser(
                userRepository, "history2@example.com"
        );

        Company company = RepositoryTestData.createCompany(
                companyRepository, "History Company 2"
        );

        JobApplication app = RepositoryTestData.createApplication(
                applicationRepository,
                user,
                company,
                "Java Developer",
                "APPLIED"
        );

        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setApplication(app);
        history.setOldStatus("APPLIED");
        history.setNewStatus("INTERVIEW");
        history.setChangedByUser(user);
        history.setChangedAt(LocalDateTime.now());

        historyRepository.save(history);

        assertThat(historyRepository.findByChangedByUserId(user.getId()))
                .hasSize(1);
    }
}
