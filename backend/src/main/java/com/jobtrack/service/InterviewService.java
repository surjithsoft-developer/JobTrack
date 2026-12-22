
package com.jobtrack.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.dto.request.InterviewRequestDto;
import com.jobtrack.dto.request.InterviewStatusUpdateRequestDto;
import com.jobtrack.dto.response.InterviewResponseDto;
import com.jobtrack.entity.Interview;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.InterviewMapper;
import com.jobtrack.repository.InterviewRepository;
import com.jobtrack.repository.JobApplicationRepository;

@Service
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final InterviewMapper interviewMapper;

    public InterviewService(
            InterviewRepository interviewRepository,
            JobApplicationRepository jobApplicationRepository,
            InterviewMapper interviewMapper) {

        this.interviewRepository = interviewRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.interviewMapper = interviewMapper;
    }

    @Transactional
    public InterviewResponseDto createInterview(
            Long userId,
            InterviewRequestDto requestDto) {

        JobApplication application =
                getOwnedApplication(requestDto.getApplicationId(), userId);

        Interview interview = interviewMapper.toEntity(requestDto);
        interview.setApplication(application);

        // Every new interview starts as SCHEDULED.
        interview.setStatus("SCHEDULED");

        // Do not overwrite OFFER or REJECTED.
        if ("APPLIED".equals(application.getStatus())) {
            application.setStatus("INTERVIEW");
        }

        Interview savedInterview = interviewRepository.save(interview);

        return mapToResponse(savedInterview);
    }

    @Transactional(readOnly = true)
    public InterviewResponseDto getInterviewById(
            Long interviewId,
            Long userId) {

        Interview interview = getOwnedInterview(interviewId, userId);

        return mapToResponse(interview);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponseDto> getInterviewsByApplication(
            Long applicationId,
            Long userId) {

        getOwnedApplication(applicationId, userId);

        return interviewRepository
                .findByApplication_IdAndApplication_User_IdAndApplication_DeletedAtIsNull(
                        applicationId, userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewResponseDto> getInterviewsByStatus(
            Long userId,
            String status) {

        return interviewRepository
                .findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(
                        userId, status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public InterviewResponseDto updateInterview(
            Long interviewId,
            Long userId,
            InterviewRequestDto requestDto) {

        Interview interview = getOwnedInterview(interviewId, userId);

        if (!"SCHEDULED".equals(interview.getStatus())) {
            throw new IllegalStateException(
                    "Only scheduled interviews can be edited");
        }

        JobApplication application =
                getOwnedApplication(requestDto.getApplicationId(), userId);

        interview.setApplication(application);
        interview.setInterviewType(requestDto.getInterviewType());
        interview.setInterviewRound(requestDto.getInterviewRound());
        interview.setScheduledAt(requestDto.getScheduledAt());
        interview.setDurationMinutes(requestDto.getDurationMinutes());
        interview.setMeetingLink(requestDto.getMeetingLink());
        interview.setLocation(requestDto.getLocation());
        interview.setInterviewerName(requestDto.getInterviewerName());
        interview.setNotes(requestDto.getNotes());

        // Status is intentionally not updated through this endpoint.
        Interview updatedInterview = interviewRepository.save(interview);

        return mapToResponse(updatedInterview);
    }

    @Transactional
    public InterviewResponseDto updateInterviewStatus(
            Long interviewId,
            Long userId,
            InterviewStatusUpdateRequestDto requestDto) {

        Interview interview = getOwnedInterview(interviewId, userId);

        if (!"SCHEDULED".equals(interview.getStatus())) {
            throw new IllegalStateException(
                    "Only scheduled interviews can change status");
        }

        interview.setStatus(requestDto.getStatus());

        Interview updatedInterview = interviewRepository.save(interview);

        return mapToResponse(updatedInterview);
    }

    @Transactional
    public void deleteInterview(Long interviewId, Long userId) {

        Interview interview = getOwnedInterview(interviewId, userId);

        // Preserve completed and cancelled interviews as history.
        if (!"SCHEDULED".equals(interview.getStatus())) {
            throw new IllegalStateException(
                    "Only scheduled interviews can be deleted");
        }

        interviewRepository.delete(interview);
    }

    private Interview getOwnedInterview(
            Long interviewId,
            Long userId) {

        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Interview not found"));

        if (!interview.getApplication().getUser().getId().equals(userId)
                || interview.getApplication().getDeletedAt() != null) {

            throw new ResourceNotFoundException("Interview not found");
        }

        return interview;
    }

    private JobApplication getOwnedApplication(
            Long applicationId,
            Long userId) {

        JobApplication application = jobApplicationRepository.findById(applicationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Application not found"));

        if (!application.getUser().getId().equals(userId)
                || application.getDeletedAt() != null) {

            throw new ResourceNotFoundException("Application not found");
        }

        return application;
    }

    private InterviewResponseDto mapToResponse(Interview interview) {
        InterviewResponseDto response =
                interviewMapper.toResponseDto(interview);

        JobApplication application = interview.getApplication();

        response.setApplicationId(application.getId());
        response.setJobTitle(application.getJobTitle());

        if (application.getCompany() != null) {
            response.setCompanyName(application.getCompany().getName());
        }

        return response;
    }
}
