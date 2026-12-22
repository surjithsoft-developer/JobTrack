
package com.jobtrack.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.jobtrack.dto.request.InterviewRequestDto;
import com.jobtrack.dto.request.InterviewStatusUpdateRequestDto;
import com.jobtrack.dto.response.InterviewResponseDto;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.service.InterviewService;

@RestController
@RequestMapping("/api/v1/interviews")
public class InterviewController {

    private final InterviewService interviewService;
    private final UserRepository userRepository;

    public InterviewController(
            InterviewService interviewService,
            UserRepository userRepository) {
        this.interviewService = interviewService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<InterviewResponseDto> createInterview(
            Authentication authentication,
            @Valid @RequestBody InterviewRequestDto requestDto) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(interviewService.createInterview(userId, requestDto));
    }

    @GetMapping("/{interviewId}")
    public ResponseEntity<InterviewResponseDto> getInterviewById(
            @PathVariable Long interviewId,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                interviewService.getInterviewById(interviewId, userId));
    }

    @GetMapping("/application/{applicationId}")
    public ResponseEntity<List<InterviewResponseDto>> getInterviewsByApplication(
            @PathVariable Long applicationId,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                interviewService.getInterviewsByApplication(applicationId, userId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<InterviewResponseDto>> getInterviewsByStatus(
            @PathVariable String status,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                interviewService.getInterviewsByStatus(userId, status));
    }

    @PutMapping("/{interviewId}")
    public ResponseEntity<InterviewResponseDto> updateInterview(
            @PathVariable Long interviewId,
            Authentication authentication,
            @Valid @RequestBody InterviewRequestDto requestDto) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                interviewService.updateInterview(interviewId, userId, requestDto));
    }

    @PatchMapping("/{interviewId}/status")
    public ResponseEntity<InterviewResponseDto> updateInterviewStatus(
            @PathVariable Long interviewId,
            Authentication authentication,
            @Valid @RequestBody InterviewStatusUpdateRequestDto requestDto) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                interviewService.updateInterviewStatus(interviewId, userId, requestDto));
    }

    @DeleteMapping("/{interviewId}")
    public ResponseEntity<Void> deleteInterview(
            @PathVariable Long interviewId,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        interviewService.deleteInterview(interviewId, userId);

        return ResponseEntity.noContent().build();
    }

    private Long getAuthenticatedUserId(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return user.getId();
    }
}
