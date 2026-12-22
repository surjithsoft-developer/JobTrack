
package com.jobtrack.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.jobtrack.exception.ResourceNotFoundException;

@Service
public class FileStorageService {

	private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx", "png", "jpg", "jpeg");

	private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

	private final Path uploadDirectory;

	public FileStorageService(@Value("${app.file.upload-dir:uploads/documents}") String uploadDir) {

		this.uploadDirectory = Paths.get(uploadDir).toAbsolutePath().normalize();

		try {
			Files.createDirectories(this.uploadDirectory);
		} catch (IOException exception) {
			throw new IllegalStateException("Could not initialize file storage", exception);
		}
	}

	public String storeFile(MultipartFile file) {

		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("File is empty");
		}

		if (file.getSize() > MAX_FILE_SIZE) {
			throw new IllegalArgumentException("File size must not exceed 5 MB");
		}

		String rawFileName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();

		// Reject directory traversal and path separators
		if (rawFileName.contains("..") || rawFileName.contains("/") || rawFileName.contains("\\")) {
			throw new IllegalArgumentException("Invalid file name");
		}

		String originalFileName = StringUtils.cleanPath(rawFileName);

		String extension = getExtension(originalFileName);

		if (!ALLOWED_EXTENSIONS.contains(extension)) {
			throw new IllegalArgumentException("Unsupported file format");
		}

		String storedFileName = UUID.randomUUID() + "." + extension;

		Path destination = uploadDirectory.resolve(storedFileName).normalize();

		if (!destination.startsWith(uploadDirectory)) {
			throw new IllegalArgumentException("Invalid file path");
		}

		try (InputStream inputStream = file.getInputStream()) {

			Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);

			return storedFileName;

		} catch (IOException exception) {
			throw new IllegalStateException("Could not store uploaded file", exception);
		}
	}

	public byte[] loadFile(String fileName) {

		Path filePath = resolveFile(fileName);

		if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
			throw new ResourceNotFoundException("Uploaded file not found");
		}

		try {
			return Files.readAllBytes(filePath);
		} catch (IOException exception) {
			throw new IllegalStateException("Could not read uploaded file", exception);
		}
	}

	public void deleteFile(String fileName) {

		Path filePath = resolveFile(fileName);

		try {
			Files.deleteIfExists(filePath);
		} catch (IOException exception) {
			throw new IllegalStateException("Could not delete uploaded file", exception);
		}
	}

	private Path resolveFile(String fileName) {

		if (fileName == null || !fileName.matches("[a-fA-F0-9-]+\\.(pdf|doc|docx|png|jpg|jpeg)")) {
			throw new IllegalArgumentException("Invalid file name");
		}

		Path filePath = uploadDirectory.resolve(fileName).normalize();

		if (!filePath.startsWith(uploadDirectory)) {
			throw new IllegalArgumentException("Invalid file path");
		}

		return filePath;
	}

	private String getExtension(String fileName) {

		int dotIndex = fileName.lastIndexOf('.');

		if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
			throw new IllegalArgumentException("File extension is missing");
		}

		return fileName.substring(dotIndex + 1).toLowerCase();
	}
}
