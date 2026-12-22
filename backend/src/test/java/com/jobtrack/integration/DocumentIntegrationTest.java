
package com.jobtrack.integration;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.entity.Document;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.repository.DocumentRepository;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DocumentIntegrationTest {

    private static Path uploadDirectory;

    @TempDir
    static Path tempDirectory;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        uploadDirectory = tempDirectory.resolve("documents");
        registry.add("app.file.upload-dir", () -> uploadDirectory.toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private DocumentRepository documentRepository;

    private User user1;
    private User user2;

    private JobApplication application1;
    private JobApplication application2;

    @BeforeEach
    void setUp() {

        user1 = createUser("document-user1");
        user2 = createUser("document-user2");

        application1 = createApplication(user1);
        application2 = createApplication(user2);
    }

    // ---------------------------------------------------------
    // AUTHENTICATION HELPER
    // ---------------------------------------------------------

    private RequestPostProcessor authenticatedAs(User user) {
        return SecurityMockMvcRequestPostProcessors.user(
                user.getEmail()).roles("USER");
    }

    // ---------------------------------------------------------
    // UPLOAD TESTS
    // ---------------------------------------------------------

    @Test
    void uploadDocument_ShouldReturnCreated() throws Exception {

        MockMultipartFile file = createPdf();

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        user1.getId())
                        .file(file)
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.fileName").value("resume.pdf"))
                .andExpect(jsonPath("$.fileType").value("application/pdf"))
                .andExpect(jsonPath("$.downloadUrl").exists());

        org.junit.jupiter.api.Assertions.assertEquals(
                1, documentRepository.findByUserId(user1.getId()).size());
    }

    @Test
    void uploadDocument_WithApplication_ShouldReturnCreated()
            throws Exception {

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        user1.getId())
                        .file(createPdf())
                        .param("applicationId",
                                application1.getId().toString())
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId")
                        .value(application1.getId()));
    }

    @Test
    void uploadDocument_WithoutApplication_ShouldReturnCreated()
            throws Exception {

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        user1.getId())
                        .file(createPdf())
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId").doesNotExist());
    }

    @Test
    void uploadDocument_WithAnotherUsersApplication_ShouldReturnNotFound()
            throws Exception {

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        user1.getId())
                        .file(createPdf())
                        .param("applicationId",
                                application2.getId().toString())
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void uploadDocument_WithUnknownUser_ShouldReturnNotFound()
            throws Exception {

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        999999L)
                        .file(createPdf())
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void uploadDocument_WithEmptyFile_ShouldReturnBadRequest()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                new byte[0]);

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        user1.getId())
                        .file(file)
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadDocument_WithUnsupportedExtension_ShouldReturnBadRequest()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "malware.exe",
                MediaType.APPLICATION_OCTET_STREAM_VALUE,
                "test-content".getBytes());

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        user1.getId())
                        .file(file)
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadDocument_WithInvalidFileName_ShouldReturnBadRequest()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "../resume.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "test-content".getBytes());

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        user1.getId())
                        .file(file)
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadDocument_WithFileLargerThan5MB_ShouldReturnBadRequest()
            throws Exception {

        byte[] largeContent = new byte[5 * 1024 * 1024 + 1];

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "large.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                largeContent);

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload",
                        user1.getId())
                        .file(file)
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------
    // GET DOCUMENT TESTS
    // ---------------------------------------------------------

    @Test
    void getDocumentById_ShouldReturnDocument() throws Exception {

        Long documentId = uploadDocument(user1, application1);

        mockMvc.perform(
                get("/api/v1/documents/{documentId}/user/{userId}",
                        documentId, user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(documentId))
                .andExpect(jsonPath("$.fileName").value("resume.pdf"));
    }

    @Test
    void getDocumentById_WhenNotFound_ShouldReturnNotFound()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/documents/{documentId}/user/{userId}",
                        999999L, user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getDocumentById_WhenOwnedByAnotherUser_ShouldReturnNotFound()
            throws Exception {

        Long documentId = uploadDocument(user2, application2);

        mockMvc.perform(
                get("/api/v1/documents/{documentId}/user/{userId}",
                        documentId, user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllDocuments_ShouldReturnOnlyUsersDocuments()
            throws Exception {

        uploadDocument(user1, application1);
        uploadDocument(user1, null);
        uploadDocument(user2, application2);

        mockMvc.perform(
                get("/api/v1/documents/user/{userId}", user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void getAllDocuments_WhenEmpty_ShouldReturnEmptyList()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/documents/user/{userId}", user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getDocumentsByApplication_ShouldReturnDocuments()
            throws Exception {

        uploadDocument(user1, application1);
        uploadDocument(user1, application1);

        mockMvc.perform(
                get("/api/v1/documents/application/{applicationId}/user/{userId}",
                        application1.getId(), user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void getDocumentsByApplication_WhenEmpty_ShouldReturnEmptyList()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/documents/application/{applicationId}/user/{userId}",
                        application1.getId(), user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getDocumentsByApplication_WhenOwnedByAnotherUser_ShouldReturnNotFound()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/documents/application/{applicationId}/user/{userId}",
                        application2.getId(), user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------
    // DOWNLOAD TESTS
    // ---------------------------------------------------------

    @Test
    void downloadDocument_ShouldReturnFileContent() throws Exception {

        Long documentId = uploadDocument(user1, application1);

        mockMvc.perform(
                get("/api/v1/documents/{documentId}/user/{userId}/download",
                        documentId, user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"document-" + documentId + "\""))
                .andExpect(content().bytes(
                        "Test PDF content".getBytes()));
    }

    @Test
    void downloadDocument_WhenNotFound_ShouldReturnNotFound()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/documents/{documentId}/user/{userId}/download",
                        999999L, user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void downloadDocument_WhenOwnedByAnotherUser_ShouldReturnNotFound()
            throws Exception {

        Long documentId = uploadDocument(user2, application2);

        mockMvc.perform(
                get("/api/v1/documents/{documentId}/user/{userId}/download",
                        documentId, user1.getId())
                        .with(authenticatedAs(user1)))
                .andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------
    // DELETE TESTS
    // ---------------------------------------------------------

    @Test
    void deleteDocument_ShouldDeleteDocumentAndPhysicalFile()
            throws Exception {

        Long documentId = uploadDocument(user1, application1);

        Document document = documentRepository.findById(documentId)
                .orElseThrow();

        Path storedFile = uploadDirectory.resolve(
                document.getFilePath());

        org.junit.jupiter.api.Assertions.assertTrue(
                Files.exists(storedFile));

        mockMvc.perform(
                delete("/api/v1/documents/{documentId}/user/{userId}",
                        documentId, user1.getId())
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertFalse(
                documentRepository.existsById(documentId));

        org.junit.jupiter.api.Assertions.assertFalse(
                Files.exists(storedFile));
    }

    @Test
    void deleteDocument_WhenNotFound_ShouldReturnNotFound()
            throws Exception {

        mockMvc.perform(
                delete("/api/v1/documents/{documentId}/user/{userId}",
                        999999L, user1.getId())
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteDocument_WhenOwnedByAnotherUser_ShouldReturnNotFound()
            throws Exception {

        Long documentId = uploadDocument(user2, application2);

        mockMvc.perform(
                delete("/api/v1/documents/{documentId}/user/{userId}",
                        documentId, user1.getId())
                        .with(authenticatedAs(user1))
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------
    // SECURITY TESTS
    // ---------------------------------------------------------

    @Test
    void getDocuments_WithoutAuthentication_ShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/documents/user/{userId}", 1L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void uploadDocument_WithoutAuthentication_ShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(
                multipart("/api/v1/documents/user/{userId}/upload", 1L)
                        .file(createPdf())
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------
    // HELPERS
    // ---------------------------------------------------------

    private User createUser(String prefix) {

        User user = new User();

        user.setFullName("Document Test User");
        user.setEmail(
                prefix + "-" + UUID.randomUUID() + "@example.com");
        user.setPassword("encoded-test-password");
        user.setRole("USER");
        user.setActive(true);

        return userRepository.save(user);
    }

    private JobApplication createApplication(User user) {

        JobApplication application = new JobApplication();

        application.setUser(user);
        application.setJobTitle("Java Developer");
        application.setJobType("FULL_TIME");
        application.setLocation("Bengaluru");
        application.setStatus("APPLIED");
        application.setAppliedAt(LocalDate.now());

        return jobApplicationRepository.save(application);
    }

    private MockMultipartFile createPdf() {

        return new MockMultipartFile(
                "file",
                "resume.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "Test PDF content".getBytes());
    }

    private Long uploadDocument(
            User user,
            JobApplication application) throws Exception {

        var request = multipart(
                "/api/v1/documents/user/{userId}/upload",
                user.getId())
                .file(createPdf())
                .with(authenticatedAs(user))
                .with(csrf());

        if (application != null) {
            request.param(
                    "applicationId",
                    application.getId().toString());
        }

        String response = mockMvc.perform(request)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(response)
                .get("id")
                .asLong();
    }
}
