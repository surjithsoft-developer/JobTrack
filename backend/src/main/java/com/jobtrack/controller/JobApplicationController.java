
package com.jobtrack.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.jobtrack.dto.request.JobApplicationRequestDto;
import com.jobtrack.dto.request.JobApplicationStatusUpdateRequestDto;
import com.jobtrack.dto.response.JobApplicationResponseDto;
import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.service.JobApplicationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/applications")
public class JobApplicationController {

	private final JobApplicationService jobApplicationService;
	private final UserRepository userRepository;

	public JobApplicationController(JobApplicationService jobApplicationService, UserRepository userRepository) {

		this.jobApplicationService = jobApplicationService;
		this.userRepository = userRepository;
	}

	@PostMapping("/user/{userId}")
	public ResponseEntity<JobApplicationResponseDto> createApplication(@PathVariable Long userId,
			@Valid @RequestBody JobApplicationRequestDto requestDto, Authentication authentication) {

		verifyOwnership(userId, authentication);

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(jobApplicationService.createApplication(userId, requestDto));
	}

	@GetMapping("/{applicationId}/user/{userId}")
	public ResponseEntity<JobApplicationResponseDto> getApplicationById(@PathVariable Long applicationId,
			@PathVariable Long userId, Authentication authentication) {

		verifyOwnership(userId, authentication);

		return ResponseEntity.ok(jobApplicationService.getApplicationById(applicationId, userId));
	}

	@GetMapping("/user/{userId}")
	public ResponseEntity<List<JobApplicationResponseDto>> getAllApplications(@PathVariable Long userId,
			Authentication authentication) {

		verifyOwnership(userId, authentication);

		return ResponseEntity.ok(jobApplicationService.getAllApplications(userId));
	}

	@PutMapping("/{applicationId}/user/{userId}")
	public ResponseEntity<JobApplicationResponseDto> updateApplication(@PathVariable Long applicationId,
			@PathVariable Long userId, @Valid @RequestBody JobApplicationRequestDto requestDto,
			Authentication authentication) {

		verifyOwnership(userId, authentication);

		return ResponseEntity.ok(jobApplicationService.updateApplication(applicationId, userId, requestDto));
	}

	@PatchMapping("/{applicationId}/user/{userId}/status")
	public ResponseEntity<JobApplicationResponseDto> updateApplicationStatus(@PathVariable Long applicationId,
			@PathVariable Long userId, @Valid @RequestBody JobApplicationStatusUpdateRequestDto requestDto,
			Authentication authentication) {

		verifyOwnership(userId, authentication);

		return ResponseEntity
				.ok(jobApplicationService.updateApplicationStatus(applicationId, userId, requestDto.getStatus()));
	}

	@DeleteMapping("/{applicationId}/user/{userId}")
	public ResponseEntity<Void> deleteApplication(@PathVariable Long applicationId, @PathVariable Long userId,
			Authentication authentication) {

		verifyOwnership(userId, authentication);

		jobApplicationService.deleteApplication(applicationId, userId);

		return ResponseEntity.noContent().build();
	}

	private void verifyOwnership(Long userId, Authentication authentication) {

		User authenticatedUser = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new AccessDeniedException("Access denied"));

		if (!authenticatedUser.getId().equals(userId)) {
			throw new AccessDeniedException("You cannot access another user's applications");
		}
	}
	
	@GetMapping("/company/{companyId}/user/{userId}")
	public ResponseEntity<List<JobApplicationResponseDto>> getApplicationsByCompany(
	        @PathVariable Long companyId,
	        @PathVariable Long userId,
	        Authentication authentication) {

	    verifyOwnership(userId, authentication);

	    return ResponseEntity.ok(
	            jobApplicationService.getApplicationsByCompany(companyId, userId));
	}
}
