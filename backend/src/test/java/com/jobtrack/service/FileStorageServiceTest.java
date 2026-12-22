
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.jobtrack.exception.ResourceNotFoundException;

class FileStorageServiceTest {

	@TempDir
	Path tempDir;

	private FileStorageService fileStorageService;

	@BeforeEach
	void setUp() {
		fileStorageService = new FileStorageService(tempDir.resolve("uploads").toString());
	}

	@Test
	void storeFile_ShouldStorePdfSuccessfully() throws IOException {

		MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf",
				"PDF content".getBytes());

		String storedFileName = fileStorageService.storeFile(file);

		assertNotNull(storedFileName);
		assertTrue(storedFileName.matches("[a-fA-F0-9-]+\\.pdf"));
		assertTrue(Files.exists(tempDir.resolve("uploads").resolve(storedFileName)));
	}

	@Test
	void storeFile_ShouldStoreUppercaseExtensionAsLowercase() {

		MockMultipartFile file = new MockMultipartFile("file", "resume.PDF", "application/pdf",
				"PDF content".getBytes());

		String storedFileName = fileStorageService.storeFile(file);

		assertTrue(storedFileName.endsWith(".pdf"));
	}

	@Test
	void storeFile_ShouldThrowExceptionWhenFileIsNull() {

		assertThrows(IllegalArgumentException.class, () -> fileStorageService.storeFile(null));
	}

	@Test
	void storeFile_ShouldThrowExceptionWhenFileIsEmpty() {

		MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", new byte[0]);

		assertThrows(IllegalArgumentException.class, () -> fileStorageService.storeFile(file));
	}

	@Test
	void storeFile_ShouldThrowExceptionWhenFileExceeds5MB() {

		byte[] content = new byte[5 * 1024 * 1024 + 1];

		MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", content);

		assertThrows(IllegalArgumentException.class, () -> fileStorageService.storeFile(file));
	}

	@Test
	void storeFile_ShouldThrowExceptionForUnsupportedExtension() {

		MockMultipartFile file = new MockMultipartFile("file", "resume.exe", "application/octet-stream",
				"content".getBytes());

		assertThrows(IllegalArgumentException.class, () -> fileStorageService.storeFile(file));
	}

	@Test
	void storeFile_ShouldThrowExceptionWhenExtensionIsMissing() {

		MockMultipartFile file = new MockMultipartFile("file", "resume", "application/octet-stream",
				"content".getBytes());

		assertThrows(IllegalArgumentException.class, () -> fileStorageService.storeFile(file));
	}

	@Test
	void storeFile_ShouldRejectPathTraversal() {

		MockMultipartFile file = new MockMultipartFile("file", "../outside.pdf", "application/pdf",
				"content".getBytes());

		assertThrows(IllegalArgumentException.class, () -> fileStorageService.storeFile(file));
	}

	@Test
	void loadFile_ShouldReturnFileContent() {

		byte[] expectedContent = "Resume document content".getBytes();

		MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", expectedContent);

		String storedFileName = fileStorageService.storeFile(file);

		byte[] actualContent = fileStorageService.loadFile(storedFileName);

		assertArrayEquals(expectedContent, actualContent);
	}

	@Test
	void loadFile_ShouldThrowExceptionWhenFileDoesNotExist() {

		String missingFileName = UUID.randomUUID() + ".pdf";

		assertThrows(ResourceNotFoundException.class, () -> fileStorageService.loadFile(missingFileName));
	}

	@Test
	void loadFile_ShouldRejectInvalidFileName() {

		assertThrows(IllegalArgumentException.class, () -> fileStorageService.loadFile("../resume.pdf"));
	}

	@Test
	void deleteFile_ShouldDeleteExistingFile() throws IOException {

		MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "content".getBytes());

		String storedFileName = fileStorageService.storeFile(file);

		Path storedPath = tempDir.resolve("uploads").resolve(storedFileName);

		assertTrue(Files.exists(storedPath));

		fileStorageService.deleteFile(storedFileName);

		assertFalse(Files.exists(storedPath));
	}

	@Test
	void deleteFile_ShouldNotThrowExceptionWhenFileDoesNotExist() {

		String missingFileName = UUID.randomUUID() + ".pdf";

		assertDoesNotThrow(() -> fileStorageService.deleteFile(missingFileName));
	}

	@Test
	void deleteFile_ShouldRejectInvalidFileName() {

		assertThrows(IllegalArgumentException.class, () -> fileStorageService.deleteFile("../resume.pdf"));
	}

	@Test
	void storeFile_ShouldThrowIllegalStateExceptionWhenInputStreamFails() throws IOException {

		MultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "content".getBytes()) {

			@Override
			public InputStream getInputStream() throws IOException {
				throw new IOException("Simulated input stream failure");
			}
		};

		assertThrows(IllegalStateException.class, () -> fileStorageService.storeFile(file));
	}

	@Test
	void constructor_ShouldThrowExceptionWhenUploadDirectoryCannotBeCreated() throws IOException {

		Path existingFile = tempDir.resolve("existing-file");
		Files.createFile(existingFile);

		assertThrows(IllegalStateException.class, () -> new FileStorageService(existingFile.toString()));
	}
}
