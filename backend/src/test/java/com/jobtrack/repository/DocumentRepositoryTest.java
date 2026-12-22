
package com.jobtrack.repository;

import com.jobtrack.entity.*;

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
class DocumentRepositoryTest {

    @Autowired
    DocumentRepository repository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    CompanyRepository companyRepository;

    @Autowired
    JobApplicationRepository applicationRepository;

    private Document createDocument(
            User user,
            JobApplication app,
            String name
    ) {
        Document document = new Document();

        document.setUser(user);
        document.setApplication(app);
        document.setFileName(name);
        document.setFileType("PDF");
        document.setFilePath("/uploads/" + name);
        document.setFileSize(1024L);

        return repository.saveAndFlush(document);
    }

    @Test
    void findByUserId_ShouldReturnOnlyUserDocuments() {

        User user1 = RepositoryTestData.createUser(
                userRepository, "doc1@example.com"
        );

        User user2 = RepositoryTestData.createUser(
                userRepository, "doc2@example.com"
        );

        Company company = RepositoryTestData.createCompany(
                companyRepository, "Document Company"
        );

        JobApplication app1 = RepositoryTestData.createApplication(
                applicationRepository,
                user1,
                company,
                "Java Developer",
                "APPLIED"
        );

        JobApplication app2 = RepositoryTestData.createApplication(
                applicationRepository,
                user2,
                company,
                "Python Developer",
                "APPLIED"
        );

        createDocument(user1, app1, "resume1.pdf");
        createDocument(user2, app2, "resume2.pdf");

        assertThat(repository.findByUserId(user1.getId()))
                .hasSize(1);
    }

    @Test
    void findByApplicationIdAndUserId_ShouldReturnMatchingDocuments() {

        User user = RepositoryTestData.createUser(
                userRepository, "doc3@example.com"
        );

        Company company = RepositoryTestData.createCompany(
                companyRepository, "Document Company 2"
        );

        JobApplication app = RepositoryTestData.createApplication(
                applicationRepository,
                user,
                company,
                "Java Developer",
                "APPLIED"
        );

        createDocument(user, app, "resume.pdf");
        createDocument(user, app, "cover-letter.pdf");

        assertThat(
                repository.findByApplicationIdAndUserId(
                        app.getId(), user.getId()
                )
        ).hasSize(2);

        assertThat(
                repository.findByApplicationIdAndUserId(
                        app.getId(), 999999L
                )
        ).isEmpty();
    }
}
