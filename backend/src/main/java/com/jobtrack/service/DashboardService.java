
package com.jobtrack.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.jobtrack.dto.response.DashboardSummaryResponseDto;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.InterviewRepository;
import com.jobtrack.repository.ReminderRepository;

@Service
public class DashboardService {

	private final JobApplicationRepository jobApplicationRepository;
	private final InterviewRepository interviewRepository;
	private final ReminderRepository reminderRepository;

	public DashboardService(JobApplicationRepository jobApplicationRepository, InterviewRepository interviewRepository,
			ReminderRepository reminderRepository) {

		this.jobApplicationRepository = jobApplicationRepository;
		this.interviewRepository = interviewRepository;
		this.reminderRepository = reminderRepository;
	}

	public DashboardSummaryResponseDto getDashboardSummary(Long userId) {

		DashboardSummaryResponseDto dashboard = new DashboardSummaryResponseDto();

		// Application statistics
		dashboard.setTotalApplications(jobApplicationRepository.countByUserIdAndDeletedAtIsNull(userId));

		dashboard.setAppliedCount(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "APPLIED"));

		dashboard.setInterviewCount(
				jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "INTERVIEW"));

		dashboard.setOfferCount(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "OFFER"));

		dashboard.setRejectedCount(
				jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "REJECTED"));

		// Upcoming interviews
		dashboard.setUpcomingInterviews(interviewRepository
				.countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(userId,
						LocalDateTime.now(), "SCHEDULED"));

		// Pending reminders
		dashboard.setPendingReminders(
				reminderRepository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(userId));

		return dashboard;
	}
}
