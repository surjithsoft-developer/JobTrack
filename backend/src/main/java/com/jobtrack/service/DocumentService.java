
package com.jobtrack.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Service
public class DocumentService {

	private final DocumentRepository documentRepository;
	private final UserRepository userRepository;
	private final JobApplicationRepository jobApplicationRepository;
	private final DocumentMapper documentMapper;
	private final FileStorageService fileStorageService;

	public DocumentService(DocumentRepository documentRepository, UserRepository userRepository,
			JobApplicationRepository jobApplicationRepository, DocumentMapper documentMapper,
			FileStorageService fileStorageService) {

		this.documentRepository = documentRepository;
		this.userRepository = userRepository;
		this.jobApplicationRepository = jobApplicationRepository;
		this.documentMapper = documentMapper;
		this.fileStorageService = fileStorageService;
	}

	@Transactional
	public DocumentResponseDto uploadDocument(Long userId, String authenticatedEmail, Long applicationId,
			MultipartFile file) {

		User user = getAuthenticatedUser(authenticatedEmail, userId);

		JobApplication application = null;

		if (applicationId != null) {
			application = getOwnedApplication(applicationId, user.getId());
		}

		String storedFileName = fileStorageService.storeFile(file);

		try {
			Document document = new Document();

			document.setUser(user);
			document.setApplication(application);
			document.setFileName(file.getOriginalFilename());
			document.setFileType(file.getContentType());
			document.setFilePath(storedFileName);
			document.setFileSize(file.getSize());
			Document savedDocument = documentRepository.save(document);

			return mapToResponse(savedDocument);

		} catch (RuntimeException exception) {
			fileStorageService.deleteFile(storedFileName);
			throw exception;
		}
	}

	@Transactional(readOnly = true)
	public DocumentResponseDto getDocumentById(Long documentId, Long userId, String authenticatedEmail) {

		User user = getAuthenticatedUser(authenticatedEmail, userId);

		Document document = getOwnedDocument(documentId, user.getId());

		return mapToResponse(document);
	}

	@Transactional(readOnly = true)
	public List<DocumentResponseDto> getAllDocuments(Long userId, String authenticatedEmail) {

		User user = getAuthenticatedUser(authenticatedEmail, userId);

		return documentRepository.findByUserId(user.getId()).stream().map(this::mapToResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<DocumentResponseDto> getDocumentsByApplication(Long applicationId, Long userId,
			String authenticatedEmail) {

		User user = getAuthenticatedUser(authenticatedEmail, userId);

		getOwnedApplication(applicationId, user.getId());

		return documentRepository.findByApplicationIdAndUserId(applicationId, user.getId()).stream()
				.map(this::mapToResponse).toList();
	}

	@Transactional(readOnly = true)
	public byte[] downloadDocument(Long documentId, Long userId, String authenticatedEmail) {

		User user = getAuthenticatedUser(authenticatedEmail, userId);

		Document document = getOwnedDocument(documentId, user.getId());

		return fileStorageService.loadFile(document.getFilePath());
	}

	@Transactional
	public void deleteDocument(Long documentId, Long userId, String authenticatedEmail) {

		User user = getAuthenticatedUser(authenticatedEmail, userId);

		Document document = getOwnedDocument(documentId, user.getId());

		fileStorageService.deleteFile(document.getFilePath());

		documentRepository.delete(document);
	}

	// Verify the requested user ID against the authenticated JWT identity.
	private User getAuthenticatedUser(String authenticatedEmail, Long requestedUserId) {

		User user = userRepository.findByEmail(authenticatedEmail)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		if (!user.getId().equals(requestedUserId)) {
			throw new ResourceNotFoundException("User not found");
		}

		return user;
	}

	// Verify document ownership using the authenticated user's database ID.
	private Document getOwnedDocument(Long documentId, Long userId) {

		Document document = documentRepository.findById(documentId)
				.orElseThrow(() -> new ResourceNotFoundException("Document not found"));

		if (!document.getUser().getId().equals(userId)) {
			throw new ResourceNotFoundException("Document not found");
		}

		return document;
	}

	// Verify application ownership using the authenticated user's database ID.
	private JobApplication getOwnedApplication(Long applicationId, Long userId) {

		JobApplication application = jobApplicationRepository.findById(applicationId)
				.orElseThrow(() -> new ResourceNotFoundException("Application not found"));

		if (!application.getUser().getId().equals(userId) || application.getDeletedAt() != null) {

			throw new ResourceNotFoundException("Application not found");
		}

		return application;
	}

	private DocumentResponseDto mapToResponse(Document document) {

		DocumentResponseDto response = documentMapper.toResponseDto(document);

		if (document.getApplication() != null) {
			response.setApplicationId(document.getApplication().getId());
		}

		response.setDownloadUrl(
				"/api/v1/documents/" + document.getId() + "/user/" + document.getUser().getId() + "/download");

		return response;
	}
}
