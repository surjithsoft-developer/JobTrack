
package com.jobtrack.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.dto.request.JobApplicationRequestDto;
import com.jobtrack.dto.response.JobApplicationResponseDto;
import com.jobtrack.entity.ApplicationStatusHistory;
import com.jobtrack.entity.Company;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.JobApplicationMapper;
import com.jobtrack.repository.ApplicationStatusHistoryRepository;
import com.jobtrack.repository.CompanyRepository;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.UserRepository;

@Service
public class JobApplicationService {

	private final JobApplicationRepository jobApplicationRepository;
	private final UserRepository userRepository;
	private final CompanyRepository companyRepository;
	private final ApplicationStatusHistoryRepository statusHistoryRepository;
	private final JobApplicationMapper jobApplicationMapper;
	private final ActivityLogService activityLogService;

	public JobApplicationService(JobApplicationRepository jobApplicationRepository, UserRepository userRepository,
			CompanyRepository companyRepository, ApplicationStatusHistoryRepository statusHistoryRepository,
			JobApplicationMapper jobApplicationMapper, ActivityLogService activityLogService) {

		this.jobApplicationRepository = jobApplicationRepository;
		this.userRepository = userRepository;
		this.companyRepository = companyRepository;
		this.statusHistoryRepository = statusHistoryRepository;
		this.jobApplicationMapper = jobApplicationMapper;
		this.activityLogService = activityLogService;
	}

	@Transactional
	public JobApplicationResponseDto createApplication(Long userId, JobApplicationRequestDto requestDto) {

		User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));

		JobApplication application = jobApplicationMapper.toEntity(requestDto);

		application.setUser(user);

		if (requestDto.getCompanyId() != null) {
			Company company = companyRepository.findById(requestDto.getCompanyId())
					.orElseThrow(() -> new ResourceNotFoundException("Company not found"));

			application.setCompany(company);
		}

		if (application.getStatus() == null || application.getStatus().isBlank()) {
			application.setStatus("APPLIED");
		}

		JobApplication savedApplication = jobApplicationRepository.save(application);

		saveStatusHistory(savedApplication, null, savedApplication.getStatus(), user);

		activityLogService.logActivity(userId, "APPLICATION_CREATED",
				"Created a job application for " + savedApplication.getJobTitle());

		return mapToResponse(savedApplication);
	}

	@Transactional(readOnly = true)
	public JobApplicationResponseDto getApplicationById(Long applicationId, Long userId) {

		JobApplication application = getOwnedApplication(applicationId, userId);

		return mapToResponse(application);
	}

	@Transactional(readOnly = true)
	public List<JobApplicationResponseDto> getAllApplications(Long userId) {

		return jobApplicationRepository.findByUserIdAndDeletedAtIsNull(userId).stream().map(this::mapToResponse)
				.toList();
	}

	@Transactional
	public JobApplicationResponseDto updateApplication(Long applicationId, Long userId,
			JobApplicationRequestDto requestDto) {

		JobApplication application = getOwnedApplication(applicationId, userId);

		String oldStatus = application.getStatus();

		application.setJobTitle(requestDto.getJobTitle());
		application.setJobType(requestDto.getJobType());
		application.setLocation(requestDto.getLocation());
		application.setJobUrl(requestDto.getJobUrl());
		application.setSalaryMin(requestDto.getSalaryMin());
		application.setSalaryMax(requestDto.getSalaryMax());
		application.setAppliedAt(requestDto.getAppliedAt());
		application.setDescription(requestDto.getDescription());

		if (requestDto.getStatus() != null && !requestDto.getStatus().isBlank()) {
			application.setStatus(requestDto.getStatus());
		}

		if (requestDto.getCompanyId() != null) {
			Company company = companyRepository.findById(requestDto.getCompanyId())
					.orElseThrow(() -> new ResourceNotFoundException("Company not found"));

			application.setCompany(company);
		} else {
			application.setCompany(null);
		}

		JobApplication updatedApplication = jobApplicationRepository.save(application);

		if (!oldStatus.equals(updatedApplication.getStatus())) {
			saveStatusHistory(updatedApplication, oldStatus, updatedApplication.getStatus(),
					updatedApplication.getUser());
		}

		activityLogService.logActivity(userId, "APPLICATION_UPDATED",
				"Updated job application: " + updatedApplication.getJobTitle());

		return mapToResponse(updatedApplication);
	}

	@Transactional
	public JobApplicationResponseDto updateApplicationStatus(Long applicationId, Long userId, String newStatus) {

		JobApplication application = getOwnedApplication(applicationId, userId);

		String oldStatus = application.getStatus();

		if (!newStatus.equals(oldStatus)) {

			application.setStatus(newStatus);

			JobApplication updatedApplication = jobApplicationRepository.save(application);

			saveStatusHistory(updatedApplication, oldStatus, newStatus, updatedApplication.getUser());

			activityLogService.logActivity(userId, "APPLICATION_STATUS_CHANGED", "Changed application status from "
					+ oldStatus + " to " + newStatus + " for " + updatedApplication.getJobTitle());

			return mapToResponse(updatedApplication);
		}

		return mapToResponse(application);
	}

	@Transactional
	public void deleteApplication(Long applicationId, Long userId) {

		JobApplication application = getOwnedApplication(applicationId, userId);

		String jobTitle = application.getJobTitle();

		application.setDeletedAt(LocalDateTime.now());

		jobApplicationRepository.save(application);

		activityLogService.logActivity(userId, "APPLICATION_DELETED", "Deleted job application: " + jobTitle);
	}

	private JobApplication getOwnedApplication(Long applicationId, Long userId) {

		JobApplication application = jobApplicationRepository.findById(applicationId)
				.orElseThrow(() -> new ResourceNotFoundException("Application not found"));

		if (!application.getUser().getId().equals(userId) || application.getDeletedAt() != null) {

			throw new ResourceNotFoundException("Application not found");
		}

		return application;
	}

	private void saveStatusHistory(JobApplication application, String oldStatus, String newStatus, User user) {

		ApplicationStatusHistory history = new ApplicationStatusHistory();

		history.setApplication(application);
		history.setOldStatus(oldStatus);
		history.setNewStatus(newStatus);
		history.setChangedByUser(user);

		statusHistoryRepository.save(history);
	}

	private JobApplicationResponseDto mapToResponse(JobApplication application) {

		JobApplicationResponseDto response = jobApplicationMapper.toResponseDto(application);

		if (application.getCompany() != null) {
			response.setCompanyId(application.getCompany().getId());
			response.setCompanyName(application.getCompany().getName());
		}

		return response;
	}
	
	@Transactional(readOnly = true)
	public List<JobApplicationResponseDto> getApplicationsByCompany(
	        Long companyId, Long userId) {

	    companyRepository.findById(companyId)
	            .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

	    return jobApplicationRepository
	            .findByUserIdAndCompany_IdAndDeletedAtIsNull(userId, companyId)
	            .stream()
	            .map(this::mapToResponse)
	            .toList();
	}
}
