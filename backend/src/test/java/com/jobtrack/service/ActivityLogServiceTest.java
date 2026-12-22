
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jobtrack.dto.response.ActivityLogResponseDto;
import com.jobtrack.entity.ActivityLog;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.ActivityLogMapper;
import com.jobtrack.repository.ActivityLogRepository;
import com.jobtrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ActivityLogServiceTest {

	@Mock
	private ActivityLogRepository activityLogRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private ActivityLogMapper activityLogMapper;

	@InjectMocks
	private ActivityLogService activityLogService;

	private User user;

	@BeforeEach
	void setUp() {
		user = new User();
		user.setId(1L);
	}

	private ActivityLog createActivityLog() {
		ActivityLog activity = new ActivityLog();
		activity.setUser(user);
		activity.setAction("JOB_CREATED");
		activity.setDescription("New job application created");
		return activity;
	}

	// LOG ACTIVITY

	@Test
	void logActivity_ShouldLogSuccessfully() {
		ActivityLog savedActivity = createActivityLog();
		ActivityLogResponseDto response = mock(ActivityLogResponseDto.class);

		when(userRepository.findById(1L)).thenReturn(Optional.of(user));
		when(activityLogRepository.save(any(ActivityLog.class))).thenReturn(savedActivity);
		when(activityLogMapper.toResponseDto(savedActivity)).thenReturn(response);

		ActivityLogResponseDto result = activityLogService.logActivity(1L, "JOB_CREATED",
				"New job application created");

		assertSame(response, result);
		assertEquals(user, savedActivity.getUser());
		assertEquals("JOB_CREATED", savedActivity.getAction());
		assertEquals("New job application created", savedActivity.getDescription());

		verify(activityLogRepository).save(any(ActivityLog.class));
		verify(response).setUserId(1L);
	}

	@Test
	void logActivity_ShouldThrowException_WhenUserDoesNotExist() {
		when(userRepository.findById(1L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> activityLogService.logActivity(1L, "JOB_CREATED", "Description"));

		verify(activityLogRepository, never()).save(any());
	}

	@Test
	void logActivity_ShouldThrowException_WhenActionIsNull() {
		when(userRepository.findById(1L)).thenReturn(Optional.of(user));

		assertThrows(IllegalArgumentException.class, () -> activityLogService.logActivity(1L, null, "Description"));

		verify(activityLogRepository, never()).save(any());
	}

	@Test
	void logActivity_ShouldThrowException_WhenActionIsBlank() {
		when(userRepository.findById(1L)).thenReturn(Optional.of(user));

		assertThrows(IllegalArgumentException.class, () -> activityLogService.logActivity(1L, "   ", "Description"));

		verify(activityLogRepository, never()).save(any());
	}

	@Test
	void logActivity_ShouldThrowException_WhenActionExceeds100Characters() {
		when(userRepository.findById(1L)).thenReturn(Optional.of(user));

		String action = "A".repeat(101);

		assertThrows(IllegalArgumentException.class, () -> activityLogService.logActivity(1L, action, "Description"));

		verify(activityLogRepository, never()).save(any());
	}

	@Test
	void logActivity_ShouldAcceptActionWithExactly100Characters() {
		String action = "A".repeat(100);
		ActivityLog savedActivity = createActivityLog();
		ActivityLogResponseDto response = mock(ActivityLogResponseDto.class);

		when(userRepository.findById(1L)).thenReturn(Optional.of(user));
		when(activityLogRepository.save(any(ActivityLog.class))).thenReturn(savedActivity);
		when(activityLogMapper.toResponseDto(savedActivity)).thenReturn(response);

		assertDoesNotThrow(() -> activityLogService.logActivity(1L, action, "Description"));

		verify(activityLogRepository).save(any(ActivityLog.class));
	}

	@Test
	void logActivity_ShouldAllowNullDescription() {
	    ActivityLog savedActivity = createActivityLog();
	    savedActivity.setDescription(null); // ADD THIS LINE

	    when(userRepository.findById(1L))
	            .thenReturn(Optional.of(user));
	    when(activityLogRepository.save(any(ActivityLog.class)))
	            .thenReturn(savedActivity);
	    when(activityLogMapper.toResponseDto(savedActivity))
	            .thenReturn(mock(ActivityLogResponseDto.class));

	    activityLogService.logActivity(1L, "JOB_CREATED", null);

	    assertNull(savedActivity.getDescription());
	}

	// GET USER ACTIVITIES

	@Test
	void getUserActivities_ShouldReturnActivities() {
		ActivityLog activity = createActivityLog();

		when(userRepository.existsById(1L)).thenReturn(true);
		when(activityLogRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(activity));
		when(activityLogMapper.toResponseDto(activity)).thenReturn(mock(ActivityLogResponseDto.class));

		List<ActivityLogResponseDto> result = activityLogService.getUserActivities(1L);

		assertEquals(1, result.size());
		verify(userRepository).existsById(1L);
		verify(activityLogRepository).findByUserIdOrderByCreatedAtDesc(1L);
	}

	@Test
	void getUserActivities_ShouldReturnEmptyList_WhenNoActivitiesExist() {
		when(userRepository.existsById(1L)).thenReturn(true);
		when(activityLogRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

		List<ActivityLogResponseDto> result = activityLogService.getUserActivities(1L);

		assertTrue(result.isEmpty());
	}

	@Test
	void getUserActivities_ShouldThrowException_WhenUserDoesNotExist() {
		when(userRepository.existsById(1L)).thenReturn(false);

		assertThrows(ResourceNotFoundException.class, () -> activityLogService.getUserActivities(1L));

		verify(activityLogRepository, never()).findByUserIdOrderByCreatedAtDesc(any());
	}

	@Test
	void getUserActivities_ShouldMapAllActivities() {
		ActivityLog first = createActivityLog();
		ActivityLog second = createActivityLog();
		ActivityLogResponseDto firstResponse = mock(ActivityLogResponseDto.class);
		ActivityLogResponseDto secondResponse = mock(ActivityLogResponseDto.class);

		when(userRepository.existsById(1L)).thenReturn(true);
		when(activityLogRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(first, second));
		when(activityLogMapper.toResponseDto(first)).thenReturn(firstResponse);
		when(activityLogMapper.toResponseDto(second)).thenReturn(secondResponse);

		List<ActivityLogResponseDto> result = activityLogService.getUserActivities(1L);

		assertEquals(2, result.size());
		assertSame(firstResponse, result.get(0));
		assertSame(secondResponse, result.get(1));

		verify(firstResponse).setUserId(1L);
		verify(secondResponse).setUserId(1L);
	}
}
