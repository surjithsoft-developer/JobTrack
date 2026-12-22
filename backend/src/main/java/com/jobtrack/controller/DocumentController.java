
package com.jobtrack.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.jobtrack.dto.response.DocumentResponseDto;
import com.jobtrack.service.DocumentService;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

	private final DocumentService documentService;

	public DocumentController(DocumentService documentService) {
		this.documentService = documentService;
	}

	@PostMapping(value = "/user/{userId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<DocumentResponseDto> uploadDocument(@PathVariable Long userId,
			@RequestParam(required = false) Long applicationId, @RequestParam("file") MultipartFile file,
			Authentication authentication) {

		DocumentResponseDto response = documentService.uploadDocument(userId, authentication.getName(), applicationId,
				file);

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping("/{documentId}/user/{userId}")
	public ResponseEntity<DocumentResponseDto> getDocumentById(@PathVariable Long documentId, @PathVariable Long userId,
			Authentication authentication) {

		return ResponseEntity.ok(documentService.getDocumentById(documentId, userId, authentication.getName()));
	}

	@GetMapping("/user/{userId}")
	public ResponseEntity<List<DocumentResponseDto>> getAllDocuments(@PathVariable Long userId,
			Authentication authentication) {

		return ResponseEntity.ok(documentService.getAllDocuments(userId, authentication.getName()));
	}

	@GetMapping("/application/{applicationId}/user/{userId}")
	public ResponseEntity<List<DocumentResponseDto>> getDocumentsByApplication(@PathVariable Long applicationId,
			@PathVariable Long userId, Authentication authentication) {

		return ResponseEntity
				.ok(documentService.getDocumentsByApplication(applicationId, userId, authentication.getName()));
	}

	@GetMapping("/{documentId}/user/{userId}/download")
	public ResponseEntity<byte[]> downloadDocument(@PathVariable Long documentId, @PathVariable Long userId,
			Authentication authentication) {

		byte[] file = documentService.downloadDocument(documentId, userId, authentication.getName());

		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"document-" + documentId + "\"")
				.contentType(MediaType.APPLICATION_OCTET_STREAM).body(file);
	}

	@DeleteMapping("/{documentId}/user/{userId}")
	public ResponseEntity<Void> deleteDocument(@PathVariable Long documentId, @PathVariable Long userId,
			Authentication authentication) {

		documentService.deleteDocument(documentId, userId, authentication.getName());

		return ResponseEntity.noContent().build();
	}
}
