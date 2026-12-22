
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.jobtrack.dto.response.DocumentResponseDto;
import com.jobtrack.entity.Document;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.DocumentMapper;
import com.jobtrack.repository.DocumentRepository;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

	private static final Long USER_ID = 1L;
	private static final Long OTHER_USER_ID = 2L;
	private static final Long DOCUMENT_ID = 10L;
	private static final Long APPLICATION_ID = 100L;

	private static final String USER_EMAIL = "surjith@example.com";

	@Mock
	private DocumentRepository documentRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private JobApplicationRepository jobApplicationRepository;

	@Mock
	private DocumentMapper documentMapper;

	@Mock
	private FileStorageService fileStorageService;

	@InjectMocks
	private DocumentService documentService;

	private User user;
	private JobApplication application;

	@BeforeEach
	void setUp() {

		user = new User();
		user.setId(USER_ID);
		user.setEmail(USER_EMAIL);

		application = new JobApplication();
		application.setId(APPLICATION_ID);
		application.setUser(user);
		application.setJobTitle("Java Developer");
	}

	private void mockAuthenticatedUser() {
		when(userRepository.findByEmail(USER_EMAIL)).thenReturn(Optional.of(user));
	}

	private Document createDocument() {

		Document document = new Document();
		document.setId(DOCUMENT_ID);
		document.setUser(user);
		document.setApplication(application);
		document.setFileName("resume.pdf");
		document.setFileType("application/pdf");
		document.setFilePath("stored-resume.pdf");

		return document;
	}

	private MultipartFile createFile() {

		return new MockMultipartFile("file", "resume.pdf", "application/pdf", "sample content".getBytes());
	}

	// ==========================================
	// AUTHENTICATED USER VALIDATION
	// ==========================================

	@Test
	void getAuthenticatedUser_ShouldReject_WhenUserDoesNotExist() {

		when(userRepository.findByEmail(USER_EMAIL)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> documentService.getAllDocuments(USER_ID, USER_EMAIL));

		verify(documentRepository, never()).findByUserId(any());
	}

	@Test
	void getAuthenticatedUser_ShouldReject_WhenRequestedUserIdDoesNotMatch() {

		mockAuthenticatedUser();

		assertThrows(ResourceNotFoundException.class, () -> documentService.getAllDocuments(OTHER_USER_ID, USER_EMAIL));

		verify(documentRepository, never()).findByUserId(any());
	}

	// ==========================================
	// UPLOAD DOCUMENT
	// ==========================================

	@Test
	void uploadDocument_ShouldUploadSuccessfully() {

		mockAuthenticatedUser();

		MultipartFile file = createFile();
		Document savedDocument = createDocument();

		DocumentResponseDto response = mock(DocumentResponseDto.class);

		when(fileStorageService.storeFile(file)).thenReturn("stored-resume.pdf");

		when(documentRepository.save(any(Document.class))).thenReturn(savedDocument);

		when(documentMapper.toResponseDto(savedDocument)).thenReturn(response);

		DocumentResponseDto result = documentService.uploadDocument(USER_ID, USER_EMAIL, null, file);

		assertSame(response, result);

		verify(fileStorageService).storeFile(file);
		verify(documentRepository).save(any(Document.class));
		verify(fileStorageService, never()).deleteFile(anyString());
	}

	@Test
	void uploadDocument_ShouldUploadWithApplication() {

		mockAuthenticatedUser();

		MultipartFile file = createFile();
		Document savedDocument = createDocument();

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

		when(fileStorageService.storeFile(file)).thenReturn("stored-resume.pdf");

		when(documentRepository.save(any(Document.class))).thenReturn(savedDocument);

		when(documentMapper.toResponseDto(savedDocument)).thenReturn(mock(DocumentResponseDto.class));

		documentService.uploadDocument(USER_ID, USER_EMAIL, APPLICATION_ID, file);

		verify(jobApplicationRepository).findById(APPLICATION_ID);
		verify(documentRepository).save(any(Document.class));

		assertEquals(application, savedDocument.getApplication());
	}

	@Test
	void uploadDocument_ShouldThrowException_WhenUserDoesNotExist() {

		MultipartFile file = createFile();

		when(userRepository.findByEmail(USER_EMAIL)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.uploadDocument(USER_ID, USER_EMAIL, null, file));

		verify(fileStorageService, never()).storeFile(any());
		verify(documentRepository, never()).save(any());
	}

	@Test
	void uploadDocument_ShouldThrowException_WhenApplicationDoesNotExist() {

		mockAuthenticatedUser();

		MultipartFile file = createFile();

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.uploadDocument(USER_ID, USER_EMAIL, APPLICATION_ID, file));

		verify(fileStorageService, never()).storeFile(any());
		verify(documentRepository, never()).save(any());
	}

	@Test
	void uploadDocument_ShouldReject_WhenApplicationBelongsToAnotherUser() {

		mockAuthenticatedUser();

		MultipartFile file = createFile();

		User anotherUser = new User();
		anotherUser.setId(OTHER_USER_ID);

		application.setUser(anotherUser);

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.uploadDocument(USER_ID, USER_EMAIL, APPLICATION_ID, file));

		verify(fileStorageService, never()).storeFile(any());
		verify(documentRepository, never()).save(any());
	}

	@Test
	void uploadDocument_ShouldReject_WhenApplicationIsDeleted() {

		mockAuthenticatedUser();

		MultipartFile file = createFile();

		application.setDeletedAt(java.time.LocalDateTime.now());

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.uploadDocument(USER_ID, USER_EMAIL, APPLICATION_ID, file));

		verify(fileStorageService, never()).storeFile(any());
	}

	@Test
	void uploadDocument_ShouldDeleteStoredFile_WhenDatabaseSaveFails() {

		mockAuthenticatedUser();

		MultipartFile file = createFile();

		when(fileStorageService.storeFile(file)).thenReturn("stored-resume.pdf");

		when(documentRepository.save(any(Document.class))).thenThrow(new RuntimeException("Database error"));

		assertThrows(RuntimeException.class, () -> documentService.uploadDocument(USER_ID, USER_EMAIL, null, file));

		verify(fileStorageService).deleteFile("stored-resume.pdf");
	}

	@Test
	void uploadDocument_ShouldDeleteStoredFile_WhenResponseMappingFails() {

		mockAuthenticatedUser();

		MultipartFile file = createFile();
		Document savedDocument = createDocument();

		when(fileStorageService.storeFile(file)).thenReturn("stored-resume.pdf");

		when(documentRepository.save(any(Document.class))).thenReturn(savedDocument);

		when(documentMapper.toResponseDto(savedDocument)).thenThrow(new RuntimeException("Mapping error"));

		assertThrows(RuntimeException.class, () -> documentService.uploadDocument(USER_ID, USER_EMAIL, null, file));

		verify(fileStorageService).deleteFile("stored-resume.pdf");
	}

	@Test
	void uploadDocument_ShouldReject_WhenAuthenticatedUserIdDoesNotMatch() {

		mockAuthenticatedUser();

		MultipartFile file = createFile();

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.uploadDocument(OTHER_USER_ID, USER_EMAIL, null, file));

		verify(fileStorageService, never()).storeFile(any());
		verify(documentRepository, never()).save(any());
	}

	// ==========================================
	// GET DOCUMENT BY ID
	// ==========================================

	@Test
	void getDocumentById_ShouldReturnDocument_WhenOwnedByUser() {

		mockAuthenticatedUser();

		Document document = createDocument();
		DocumentResponseDto response = mock(DocumentResponseDto.class);

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.of(document));

		when(documentMapper.toResponseDto(document)).thenReturn(response);

		DocumentResponseDto result = documentService.getDocumentById(DOCUMENT_ID, USER_ID, USER_EMAIL);

		assertSame(response, result);

		verify(documentMapper).toResponseDto(document);
		verify(response).setApplicationId(APPLICATION_ID);

		verify(response).setDownloadUrl("/api/v1/documents/10/user/1/download");
	}

	@Test
	void getDocumentById_ShouldThrowException_WhenDocumentDoesNotExist() {

		mockAuthenticatedUser();

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.getDocumentById(DOCUMENT_ID, USER_ID, USER_EMAIL));

		verify(documentMapper, never()).toResponseDto(any());
	}

	@Test
	void getDocumentById_ShouldReject_WhenDocumentBelongsToAnotherUser() {

		mockAuthenticatedUser();

		Document document = createDocument();

		User anotherUser = new User();
		anotherUser.setId(OTHER_USER_ID);

		document.setUser(anotherUser);

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.of(document));

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.getDocumentById(DOCUMENT_ID, USER_ID, USER_EMAIL));

		verify(documentMapper, never()).toResponseDto(any());
	}

	// ==========================================
	// GET ALL DOCUMENTS
	// ==========================================

	@Test
	void getAllDocuments_ShouldReturnUserDocuments() {

		mockAuthenticatedUser();

		Document document = createDocument();

		when(documentRepository.findByUserId(USER_ID)).thenReturn(List.of(document));

		when(documentMapper.toResponseDto(document)).thenReturn(mock(DocumentResponseDto.class));

		List<DocumentResponseDto> result = documentService.getAllDocuments(USER_ID, USER_EMAIL);

		assertEquals(1, result.size());

		verify(documentRepository).findByUserId(USER_ID);
	}

	@Test
	void getAllDocuments_ShouldReturnEmptyList_WhenNoDocumentsExist() {

		mockAuthenticatedUser();

		when(documentRepository.findByUserId(USER_ID)).thenReturn(List.of());

		List<DocumentResponseDto> result = documentService.getAllDocuments(USER_ID, USER_EMAIL);

		assertTrue(result.isEmpty());
	}

	// ==========================================
	// GET DOCUMENTS BY APPLICATION
	// ==========================================

	@Test
	void getDocumentsByApplication_ShouldReturnApplicationDocuments() {

		mockAuthenticatedUser();

		Document document = createDocument();

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

		when(documentRepository.findByApplicationIdAndUserId(APPLICATION_ID, USER_ID)).thenReturn(List.of(document));

		when(documentMapper.toResponseDto(document)).thenReturn(mock(DocumentResponseDto.class));

		List<DocumentResponseDto> result = documentService.getDocumentsByApplication(APPLICATION_ID, USER_ID,
				USER_EMAIL);

		assertEquals(1, result.size());

		verify(documentRepository).findByApplicationIdAndUserId(APPLICATION_ID, USER_ID);
	}

	@Test
	void getDocumentsByApplication_ShouldReturnEmptyList_WhenNoDocumentsExist() {

		mockAuthenticatedUser();

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

		when(documentRepository.findByApplicationIdAndUserId(APPLICATION_ID, USER_ID)).thenReturn(List.of());

		List<DocumentResponseDto> result = documentService.getDocumentsByApplication(APPLICATION_ID, USER_ID,
				USER_EMAIL);

		assertTrue(result.isEmpty());
	}

	@Test
	void getDocumentsByApplication_ShouldReject_WhenApplicationBelongsToAnotherUser() {

		mockAuthenticatedUser();

		User anotherUser = new User();
		anotherUser.setId(OTHER_USER_ID);

		application.setUser(anotherUser);

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.getDocumentsByApplication(APPLICATION_ID, USER_ID, USER_EMAIL));

		verify(documentRepository, never()).findByApplicationIdAndUserId(any(), any());
	}

	@Test
	void getDocumentsByApplication_ShouldThrowException_WhenApplicationDoesNotExist() {

		mockAuthenticatedUser();

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.getDocumentsByApplication(APPLICATION_ID, USER_ID, USER_EMAIL));

		verify(documentRepository, never()).findByApplicationIdAndUserId(any(), any());
	}

	@Test
	void getDocumentsByApplication_ShouldReject_WhenApplicationIsDeleted() {

		mockAuthenticatedUser();

		application.setDeletedAt(java.time.LocalDateTime.now());

		when(jobApplicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.getDocumentsByApplication(APPLICATION_ID, USER_ID, USER_EMAIL));

		verify(documentRepository, never()).findByApplicationIdAndUserId(any(), any());
	}

	// ==========================================
	// DOWNLOAD DOCUMENT
	// ==========================================

	@Test
	void downloadDocument_ShouldReturnFileBytes_WhenOwnedByUser() {

		mockAuthenticatedUser();

		Document document = createDocument();

		byte[] expected = "sample content".getBytes();

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.of(document));

		when(fileStorageService.loadFile("stored-resume.pdf")).thenReturn(expected);

		byte[] result = documentService.downloadDocument(DOCUMENT_ID, USER_ID, USER_EMAIL);

		assertArrayEquals(expected, result);

		verify(fileStorageService).loadFile("stored-resume.pdf");
	}

	@Test
	void downloadDocument_ShouldThrowException_WhenDocumentDoesNotExist() {

		mockAuthenticatedUser();

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.downloadDocument(DOCUMENT_ID, USER_ID, USER_EMAIL));

		verify(fileStorageService, never()).loadFile(anyString());
	}

	@Test
	void downloadDocument_ShouldReject_WhenDocumentBelongsToAnotherUser() {

		mockAuthenticatedUser();

		Document document = createDocument();

		User anotherUser = new User();
		anotherUser.setId(OTHER_USER_ID);

		document.setUser(anotherUser);

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.of(document));

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.downloadDocument(DOCUMENT_ID, USER_ID, USER_EMAIL));

		verify(fileStorageService, never()).loadFile(anyString());
	}

	@Test
	void downloadDocument_ShouldReject_WhenAuthenticatedUserIdDoesNotMatch() {

		mockAuthenticatedUser();

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.downloadDocument(DOCUMENT_ID, OTHER_USER_ID, USER_EMAIL));

		verify(documentRepository, never()).findById(any());
		verify(fileStorageService, never()).loadFile(anyString());
	}

	// ==========================================
	// DELETE DOCUMENT
	// ==========================================

	@Test
	void deleteDocument_ShouldDeleteFileAndDatabaseRecord_WhenOwnedByUser() {

		mockAuthenticatedUser();

		Document document = createDocument();

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.of(document));

		assertDoesNotThrow(() -> documentService.deleteDocument(DOCUMENT_ID, USER_ID, USER_EMAIL));

		verify(fileStorageService).deleteFile("stored-resume.pdf");
		verify(documentRepository).delete(document);
	}

	@Test
	void deleteDocument_ShouldThrowException_WhenDocumentDoesNotExist() {

		mockAuthenticatedUser();

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.deleteDocument(DOCUMENT_ID, USER_ID, USER_EMAIL));

		verify(fileStorageService, never()).deleteFile(anyString());
		verify(documentRepository, never()).delete(any());
	}

	@Test
	void deleteDocument_ShouldReject_WhenDocumentBelongsToAnotherUser() {

		mockAuthenticatedUser();

		Document document = createDocument();

		User anotherUser = new User();
		anotherUser.setId(OTHER_USER_ID);

		document.setUser(anotherUser);

		when(documentRepository.findById(DOCUMENT_ID)).thenReturn(Optional.of(document));

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.deleteDocument(DOCUMENT_ID, USER_ID, USER_EMAIL));

		verify(fileStorageService, never()).deleteFile(anyString());
		verify(documentRepository, never()).delete(any());
	}

	@Test
	void deleteDocument_ShouldReject_WhenAuthenticatedUserIdDoesNotMatch() {

		mockAuthenticatedUser();

		assertThrows(ResourceNotFoundException.class,
				() -> documentService.deleteDocument(DOCUMENT_ID, OTHER_USER_ID, USER_EMAIL));

		verify(documentRepository, never()).findById(any());
		verify(fileStorageService, never()).deleteFile(anyString());
		verify(documentRepository, never()).delete(any());
	}
}
