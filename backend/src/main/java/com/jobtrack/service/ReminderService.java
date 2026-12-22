
package com.jobtrack.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.dto.request.ReminderRequestDto;
import com.jobtrack.dto.response.ReminderResponseDto;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.Reminder;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.ReminderMapper;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.ReminderRepository;

@Service
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final ReminderMapper reminderMapper;

    public ReminderService(
            ReminderRepository reminderRepository,
            JobApplicationRepository jobApplicationRepository,
            ReminderMapper reminderMapper) {

        this.reminderRepository = reminderRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.reminderMapper = reminderMapper;
    }

    // Create reminder
    @Transactional
    public ReminderResponseDto createReminder(Long userId, ReminderRequestDto dto) {

        JobApplication application = getOwnedApplication(dto.getApplicationId(), userId);

        Reminder reminder = new Reminder();

        reminder.setApplication(application);
        reminder.setTitle(dto.getTitle());
        reminder.setDescription(dto.getDescription());
        reminder.setReminderAt(dto.getReminderAt());

        Reminder savedReminder = reminderRepository.save(reminder);

        return mapToResponse(savedReminder);
    }

    // Get reminder by ID
    @Transactional(readOnly = true)
    public ReminderResponseDto getReminderById(Long reminderId, Long userId) {

        Reminder reminder = getOwnedReminder(reminderId, userId);

        return mapToResponse(reminder);
    }

    // Get reminders by application
    @Transactional(readOnly = true)
    public List<ReminderResponseDto> getRemindersByApplication(
            Long applicationId, Long userId) {

        getOwnedApplication(applicationId, userId);

        return reminderRepository.findByApplicationId(applicationId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get all reminders belonging to a user
    @Transactional(readOnly = true)
    public List<ReminderResponseDto> getAllUserReminders(Long userId) {

        return jobApplicationRepository.findByUserIdAndDeletedAtIsNull(userId)
                .stream()
                .flatMap(application ->
                        reminderRepository.findByApplicationId(application.getId()).stream())
                .map(this::mapToResponse)
                .toList();
    }

    // Update reminder
    @Transactional
    public ReminderResponseDto updateReminder(
            Long reminderId, Long userId, ReminderRequestDto dto) {

        Reminder reminder = getOwnedReminder(reminderId, userId);

        JobApplication application = getOwnedApplication(dto.getApplicationId(), userId);

        reminder.setApplication(application);
        reminder.setTitle(dto.getTitle());
        reminder.setDescription(dto.getDescription());
        reminder.setReminderAt(dto.getReminderAt());

        Reminder updatedReminder = reminderRepository.save(reminder);

        return mapToResponse(updatedReminder);
    }

    // Mark reminder as completed or reopen it
    @Transactional
    public ReminderResponseDto updateReminderCompletion(
            Long reminderId, Long userId, boolean completed) {

        Reminder reminder = getOwnedReminder(reminderId, userId);

        reminder.setCompleted(completed);

        Reminder updatedReminder = reminderRepository.save(reminder);

        return mapToResponse(updatedReminder);
    }

    // Delete reminder
    @Transactional
    public void deleteReminder(Long reminderId, Long userId) {

        Reminder reminder = getOwnedReminder(reminderId, userId);

        reminderRepository.delete(reminder);
    }

    // Check application ownership
    private JobApplication getOwnedApplication(Long applicationId, Long userId) {

        return jobApplicationRepository.findById(applicationId)
                .filter(application ->
                        application.getUser().getId().equals(userId)
                        && application.getDeletedAt() == null)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Job application not found"));
    }

    // Check reminder ownership
    private Reminder getOwnedReminder(Long reminderId, Long userId) {

        Reminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Reminder not found"));

        getOwnedApplication(reminder.getApplication().getId(), userId);

        return reminder;
    }

    // Map entity to response DTO
    private ReminderResponseDto mapToResponse(Reminder reminder) {

        ReminderResponseDto response = reminderMapper.toResponseDto(reminder);

        response.setApplicationId(reminder.getApplication().getId());
        response.setTitle(reminder.getTitle());
        response.setDescription(reminder.getDescription());

        return response;
    }
}
