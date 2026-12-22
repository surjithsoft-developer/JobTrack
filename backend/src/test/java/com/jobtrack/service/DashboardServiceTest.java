
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import com.jobtrack.dto.response.DashboardSummaryResponseDto;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.InterviewRepository;
import com.jobtrack.repository.ReminderRepository;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

	@Mock
	private JobApplicationRepository jobApplicationRepository;

	@Mock
	private InterviewRepository interviewRepository;

	@Mock
	private ReminderRepository reminderRepository;

	@InjectMocks
	private DashboardService dashboardService;

	private final Long userId = 1L;

	@Test
	void getDashboardSummary_ShouldReturnAllDashboardCounts() {

		when(jobApplicationRepository.countByUserIdAndDeletedAtIsNull(userId)).thenReturn(20L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "APPLIED")).thenReturn(8L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "INTERVIEW")).thenReturn(5L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "OFFER")).thenReturn(3L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "REJECTED")).thenReturn(4L);

		when(interviewRepository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(
				eq(userId), any(LocalDateTime.class), eq("SCHEDULED"))).thenReturn(2L);

		when(reminderRepository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(userId))
				.thenReturn(6L);

		DashboardSummaryResponseDto result = dashboardService.getDashboardSummary(userId);

		assertNotNull(result);
		assertEquals(20L, result.getTotalApplications());
		assertEquals(8L, result.getAppliedCount());
		assertEquals(5L, result.getInterviewCount());
		assertEquals(3L, result.getOfferCount());
		assertEquals(4L, result.getRejectedCount());
		assertEquals(2L, result.getUpcomingInterviews());
		assertEquals(6L, result.getPendingReminders());

		verify(jobApplicationRepository).countByUserIdAndDeletedAtIsNull(userId);
		verify(jobApplicationRepository).countByUserIdAndStatusAndDeletedAtIsNull(userId, "APPLIED");
		verify(jobApplicationRepository).countByUserIdAndStatusAndDeletedAtIsNull(userId, "INTERVIEW");
		verify(jobApplicationRepository).countByUserIdAndStatusAndDeletedAtIsNull(userId, "OFFER");
		verify(jobApplicationRepository).countByUserIdAndStatusAndDeletedAtIsNull(userId, "REJECTED");

		verify(interviewRepository)
				.countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(eq(userId),
						any(LocalDateTime.class), eq("SCHEDULED"));

		verify(reminderRepository).countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(userId);
	}

	@Test
	void getDashboardSummary_ShouldReturnZeroCountsWhenNoDataExists() {

		when(jobApplicationRepository.countByUserIdAndDeletedAtIsNull(userId)).thenReturn(0L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "APPLIED")).thenReturn(0L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "INTERVIEW")).thenReturn(0L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "OFFER")).thenReturn(0L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "REJECTED")).thenReturn(0L);

		when(interviewRepository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(
				eq(userId), any(LocalDateTime.class), eq("SCHEDULED"))).thenReturn(0L);

		when(reminderRepository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(userId))
				.thenReturn(0L);

		DashboardSummaryResponseDto result = dashboardService.getDashboardSummary(userId);

		assertNotNull(result);
		assertEquals(0L, result.getTotalApplications());
		assertEquals(0L, result.getAppliedCount());
		assertEquals(0L, result.getInterviewCount());
		assertEquals(0L, result.getOfferCount());
		assertEquals(0L, result.getRejectedCount());
		assertEquals(0L, result.getUpcomingInterviews());
		assertEquals(0L, result.getPendingReminders());
	}

	@Test
	void getDashboardSummary_ShouldUseCorrectUserId() {

		Long differentUserId = 99L;

		when(jobApplicationRepository.countByUserIdAndDeletedAtIsNull(differentUserId)).thenReturn(10L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(differentUserId, "APPLIED"))
				.thenReturn(2L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(differentUserId, "INTERVIEW"))
				.thenReturn(3L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(differentUserId, "OFFER"))
				.thenReturn(1L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(differentUserId, "REJECTED"))
				.thenReturn(4L);

		when(interviewRepository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(
				eq(differentUserId), any(LocalDateTime.class), eq("SCHEDULED"))).thenReturn(1L);

		when(reminderRepository
				.countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(differentUserId))
				.thenReturn(2L);

		DashboardSummaryResponseDto result = dashboardService.getDashboardSummary(differentUserId);

		assertEquals(10L, result.getTotalApplications());

		verify(jobApplicationRepository).countByUserIdAndDeletedAtIsNull(differentUserId);

		verify(reminderRepository)
				.countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(differentUserId);
	}

	@Test
	void getDashboardSummary_ShouldUseCurrentTimeForUpcomingInterviews() {

		ArgumentCaptor<LocalDateTime> timeCaptor = ArgumentCaptor.forClass(LocalDateTime.class);

		when(jobApplicationRepository.countByUserIdAndDeletedAtIsNull(userId)).thenReturn(0L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "APPLIED")).thenReturn(0L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "INTERVIEW")).thenReturn(0L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "OFFER")).thenReturn(0L);

		when(jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "REJECTED")).thenReturn(0L);

		when(interviewRepository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(
				eq(userId), any(LocalDateTime.class), eq("SCHEDULED"))).thenReturn(0L);

		when(reminderRepository.countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(userId))
				.thenReturn(0L);

		LocalDateTime beforeCall = LocalDateTime.now();

		dashboardService.getDashboardSummary(userId);

		LocalDateTime afterCall = LocalDateTime.now();

		verify(interviewRepository)
				.countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(eq(userId),
						timeCaptor.capture(), eq("SCHEDULED"));

		LocalDateTime capturedTime = timeCaptor.getValue();

		assertNotNull(capturedTime);
		assertFalse(capturedTime.isBefore(beforeCall));
		assertFalse(capturedTime.isAfter(afterCall));
	}
}
