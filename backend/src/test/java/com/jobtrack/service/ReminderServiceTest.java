
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jobtrack.dto.request.ReminderRequestDto;
import com.jobtrack.dto.response.ReminderResponseDto;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.Reminder;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.ReminderMapper;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.ReminderRepository;

@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {

	@Mock
	private ReminderRepository reminderRepository;

	@Mock
	private JobApplicationRepository jobApplicationRepository;

	@Mock
	private ReminderMapper reminderMapper;

	@Mock
	private ReminderRequestDto requestDto;

	@InjectMocks
	private ReminderService reminderService;

	private User user;
	private User anotherUser;
	private JobApplication application;
	private Reminder reminder;

	@BeforeEach
	void setUp() {

		user = new User();
		user.setId(1L);

		anotherUser = new User();
		anotherUser.setId(2L);

		application = createApplication(10L, user);
		reminder = createReminder(100L, application);
	}

	// ---------------- CREATE REMINDER ----------------

	@Test
	void createReminder_ShouldCreateSuccessfully() {

		stubApplicationId(10L);
		stubReminderDetails();

		ReminderResponseDto response = mock(ReminderResponseDto.class);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		when(reminderRepository.save(any(Reminder.class))).thenAnswer(invocation -> invocation.getArgument(0));

		when(reminderMapper.toResponseDto(any(Reminder.class))).thenReturn(response);

		ReminderResponseDto result = reminderService.createReminder(1L, requestDto);

		assertNotNull(result);

		verify(reminderRepository).save(any(Reminder.class));
		verify(reminderMapper).toResponseDto(any(Reminder.class));
	}

	@Test
	void createReminder_ShouldThrowException_WhenApplicationDoesNotExist() {

		stubApplicationId(10L);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> reminderService.createReminder(1L, requestDto));

		verify(reminderRepository, never()).save(any());
		verifyNoInteractions(reminderMapper);
	}

	@Test
	void createReminder_ShouldThrowException_WhenApplicationBelongsToAnotherUser() {

		stubApplicationId(10L);

		JobApplication otherApplication = createApplication(10L, anotherUser);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(otherApplication));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.createReminder(1L, requestDto));

		verify(reminderRepository, never()).save(any());
	}

	@Test
	void createReminder_ShouldThrowException_WhenApplicationIsDeleted() {

		stubApplicationId(10L);

		application.setDeletedAt(LocalDateTime.now());

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.createReminder(1L, requestDto));

		verify(reminderRepository, never()).save(any());
	}

	// ---------------- GET REMINDER BY ID ----------------

	@Test
	void getReminderById_ShouldReturnReminderSuccessfully() {

		ReminderResponseDto response = mock(ReminderResponseDto.class);

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		when(reminderMapper.toResponseDto(reminder)).thenReturn(response);

		ReminderResponseDto result = reminderService.getReminderById(100L, 1L);

		assertNotNull(result);

		verify(reminderRepository).findById(100L);
		verify(reminderMapper).toResponseDto(reminder);
	}

	@Test
	void getReminderById_ShouldThrowException_WhenReminderDoesNotExist() {

		when(reminderRepository.findById(100L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> reminderService.getReminderById(100L, 1L));

		verifyNoInteractions(reminderMapper);
	}

	@Test
	void getReminderById_ShouldThrowException_WhenReminderBelongsToAnotherUser() {

		JobApplication otherApplication = createApplication(10L, anotherUser);

		Reminder otherReminder = createReminder(100L, otherApplication);

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(otherReminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(otherApplication));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.getReminderById(100L, 1L));

		verifyNoInteractions(reminderMapper);
	}

	@Test
	void getReminderById_ShouldThrowException_WhenApplicationIsDeleted() {

		application.setDeletedAt(LocalDateTime.now());

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.getReminderById(100L, 1L));

		verifyNoInteractions(reminderMapper);
	}

	// ---------------- GET REMINDERS BY APPLICATION ----------------

	@Test
	void getRemindersByApplication_ShouldReturnRemindersSuccessfully() {

		Reminder secondReminder = createReminder(101L, application);

		ReminderResponseDto firstResponse = mock(ReminderResponseDto.class);
		ReminderResponseDto secondResponse = mock(ReminderResponseDto.class);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		when(reminderRepository.findByApplicationId(10L)).thenReturn(List.of(reminder, secondReminder));

		when(reminderMapper.toResponseDto(reminder)).thenReturn(firstResponse);

		when(reminderMapper.toResponseDto(secondReminder)).thenReturn(secondResponse);

		List<ReminderResponseDto> result = reminderService.getRemindersByApplication(10L, 1L);

		assertEquals(2, result.size());

		verify(reminderRepository).findByApplicationId(10L);
		verify(reminderMapper, times(2)).toResponseDto(any(Reminder.class));
	}

	@Test
	void getRemindersByApplication_ShouldReturnEmptyList_WhenNoRemindersExist() {

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		when(reminderRepository.findByApplicationId(10L)).thenReturn(List.of());

		List<ReminderResponseDto> result = reminderService.getRemindersByApplication(10L, 1L);

		assertTrue(result.isEmpty());

		verifyNoInteractions(reminderMapper);
	}

	@Test
	void getRemindersByApplication_ShouldThrowException_WhenApplicationDoesNotExist() {

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> reminderService.getRemindersByApplication(10L, 1L));

		verify(reminderRepository, never()).findByApplicationId(any());
	}

	@Test
	void getRemindersByApplication_ShouldThrowException_WhenApplicationBelongsToAnotherUser() {

		JobApplication otherApplication = createApplication(10L, anotherUser);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(otherApplication));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.getRemindersByApplication(10L, 1L));

		verify(reminderRepository, never()).findByApplicationId(any());
	}

	@Test
	void getRemindersByApplication_ShouldThrowException_WhenApplicationIsDeleted() {

		application.setDeletedAt(LocalDateTime.now());

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.getRemindersByApplication(10L, 1L));

		verify(reminderRepository, never()).findByApplicationId(any());
	}

	// ---------------- GET ALL USER REMINDERS ----------------

	@Test
	void getAllUserReminders_ShouldReturnAllUserReminders() {

		JobApplication secondApplication = createApplication(20L, user);

		Reminder secondReminder = createReminder(200L, secondApplication);

		ReminderResponseDto firstResponse = mock(ReminderResponseDto.class);
		ReminderResponseDto secondResponse = mock(ReminderResponseDto.class);

		when(jobApplicationRepository.findByUserIdAndDeletedAtIsNull(1L))
				.thenReturn(List.of(application, secondApplication));

		when(reminderRepository.findByApplicationId(10L)).thenReturn(List.of(reminder));

		when(reminderRepository.findByApplicationId(20L)).thenReturn(List.of(secondReminder));

		when(reminderMapper.toResponseDto(reminder)).thenReturn(firstResponse);

		when(reminderMapper.toResponseDto(secondReminder)).thenReturn(secondResponse);

		List<ReminderResponseDto> result = reminderService.getAllUserReminders(1L);

		assertEquals(2, result.size());

		verify(reminderRepository).findByApplicationId(10L);
		verify(reminderRepository).findByApplicationId(20L);
	}

	@Test
	void getAllUserReminders_ShouldReturnEmptyList_WhenUserHasNoApplications() {

		when(jobApplicationRepository.findByUserIdAndDeletedAtIsNull(1L)).thenReturn(List.of());

		List<ReminderResponseDto> result = reminderService.getAllUserReminders(1L);

		assertTrue(result.isEmpty());

		verifyNoInteractions(reminderRepository, reminderMapper);
	}

	@Test
	void getAllUserReminders_ShouldReturnEmptyList_WhenApplicationsHaveNoReminders() {

		when(jobApplicationRepository.findByUserIdAndDeletedAtIsNull(1L)).thenReturn(List.of(application));

		when(reminderRepository.findByApplicationId(10L)).thenReturn(List.of());

		List<ReminderResponseDto> result = reminderService.getAllUserReminders(1L);

		assertTrue(result.isEmpty());

		verifyNoInteractions(reminderMapper);
	}

	// ---------------- UPDATE REMINDER ----------------

	@Test
	void updateReminder_ShouldUpdateSuccessfully() {

		stubApplicationId(10L);
		stubReminderDetails();

		ReminderResponseDto response = mock(ReminderResponseDto.class);

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		when(reminderRepository.save(reminder)).thenReturn(reminder);

		when(reminderMapper.toResponseDto(reminder)).thenReturn(response);

		ReminderResponseDto result = reminderService.updateReminder(100L, 1L, requestDto);

		assertNotNull(result);

		verify(reminderRepository).save(reminder);
		verify(reminderMapper).toResponseDto(reminder);
	}

	@Test
	void updateReminder_ShouldThrowException_WhenReminderDoesNotExist() {

		when(reminderRepository.findById(100L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> reminderService.updateReminder(100L, 1L, requestDto));

		verify(reminderRepository, never()).save(any());
		verifyNoInteractions(reminderMapper);
	}

	@Test
	void updateReminder_ShouldThrowException_WhenExistingReminderBelongsToAnotherUser() {

		JobApplication otherApplication = createApplication(10L, anotherUser);

		Reminder otherReminder = createReminder(100L, otherApplication);

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(otherReminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(otherApplication));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.updateReminder(100L, 1L, requestDto));

		verify(reminderRepository, never()).save(any());
	}

	@Test
	void updateReminder_ShouldThrowException_WhenExistingApplicationIsDeleted() {

		application.setDeletedAt(LocalDateTime.now());

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.updateReminder(100L, 1L, requestDto));

		verify(reminderRepository, never()).save(any());
	}

	@Test
	void updateReminder_ShouldThrowException_WhenNewApplicationDoesNotExist() {

		stubApplicationId(20L);

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		when(jobApplicationRepository.findById(20L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> reminderService.updateReminder(100L, 1L, requestDto));

		verify(reminderRepository, never()).save(any());
	}

	@Test
	void updateReminder_ShouldThrowException_WhenNewApplicationBelongsToAnotherUser() {

		stubApplicationId(20L);

		JobApplication otherApplication = createApplication(20L, anotherUser);

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		when(jobApplicationRepository.findById(20L)).thenReturn(Optional.of(otherApplication));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.updateReminder(100L, 1L, requestDto));

		verify(reminderRepository, never()).save(any());
	}

	@Test
	void updateReminder_ShouldThrowException_WhenNewApplicationIsDeleted() {

		stubApplicationId(20L);

		JobApplication deletedApplication = createApplication(20L, user);

		deletedApplication.setDeletedAt(LocalDateTime.now());

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		when(jobApplicationRepository.findById(20L)).thenReturn(Optional.of(deletedApplication));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.updateReminder(100L, 1L, requestDto));

		verify(reminderRepository, never()).save(any());
	}

	// ---------------- DELETE REMINDER ----------------

	@Test
	void deleteReminder_ShouldDeleteSuccessfully() {

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		assertDoesNotThrow(() -> reminderService.deleteReminder(100L, 1L));

		verify(reminderRepository).delete(reminder);
	}

	@Test
	void deleteReminder_ShouldThrowException_WhenReminderDoesNotExist() {

		when(reminderRepository.findById(100L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> reminderService.deleteReminder(100L, 1L));

		verify(reminderRepository, never()).delete(any());
	}

	@Test
	void deleteReminder_ShouldThrowException_WhenReminderBelongsToAnotherUser() {

		JobApplication otherApplication = createApplication(10L, anotherUser);

		Reminder otherReminder = createReminder(100L, otherApplication);

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(otherReminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(otherApplication));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.deleteReminder(100L, 1L));

		verify(reminderRepository, never()).delete(any());
	}

	@Test
	void deleteReminder_ShouldThrowException_WhenApplicationIsDeleted() {

		application.setDeletedAt(LocalDateTime.now());

		when(reminderRepository.findById(100L)).thenReturn(Optional.of(reminder));

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class, () -> reminderService.deleteReminder(100L, 1L));

		verify(reminderRepository, never()).delete(any());
	}

	// ---------------- HELPER METHODS ----------------

	private void stubApplicationId(Long applicationId) {
		when(requestDto.getApplicationId()).thenReturn(applicationId);
	}

	private void stubReminderDetails() {
		when(requestDto.getTitle()).thenReturn("Follow up with recruiter");
		when(requestDto.getDescription()).thenReturn("Send an email regarding application status");
	}

	private JobApplication createApplication(Long id, User owner) {

		JobApplication jobApplication = new JobApplication();
		jobApplication.setId(id);
		jobApplication.setUser(owner);

		return jobApplication;
	}

	private Reminder createReminder(Long id, JobApplication jobApplication) {

		Reminder reminder = new Reminder();
		reminder.setId(id);
		reminder.setApplication(jobApplication);
		reminder.setTitle("Follow up with recruiter");
		reminder.setDescription("Send an email regarding application status");

		return reminder;
	}
}
