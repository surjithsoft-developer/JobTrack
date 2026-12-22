
package com.jobtrack.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.dto.response.ActivityLogResponseDto;
import com.jobtrack.entity.ActivityLog;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.ActivityLogMapper;
import com.jobtrack.repository.ActivityLogRepository;
import com.jobtrack.repository.UserRepository;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;
    private final UserRepository userRepository;
    private final ActivityLogMapper activityLogMapper;

    public ActivityLogService(
            ActivityLogRepository activityLogRepository,
            UserRepository userRepository,
            ActivityLogMapper activityLogMapper) {

        this.activityLogRepository = activityLogRepository;
        this.userRepository = userRepository;
        this.activityLogMapper = activityLogMapper;
    }

    // Backward-compatible method for activities without an entity association
    @Transactional
    public ActivityLogResponseDto logActivity(
            Long userId,
            String action,
            String description) {

        return logActivity(userId, action, description, null, null, null);
    }

    // Log activities with entity and optional application association
    @Transactional
    public ActivityLogResponseDto logActivity(
            Long userId,
            String action,
            String description,
            String entityType,
            Long entityId,
            JobApplication application) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        validateActivity(action, entityType, entityId);

        if (application != null) {
            if (application.getUser() == null ||
                    !Objects.equals(application.getUser().getId(), userId)) {
                throw new IllegalArgumentException(
                        "Application does not belong to this user");
            }
        }

        ActivityLog activityLog = new ActivityLog();

        activityLog.setUser(user);
        activityLog.setAction(action);
        activityLog.setDescription(description);
        activityLog.setEntityType(entityType);
        activityLog.setEntityId(entityId);
        activityLog.setApplication(application);

        ActivityLog savedActivity =
                activityLogRepository.save(activityLog);

        return mapToResponse(savedActivity);
    }

    // Dashboard: retrieve all activities belonging to a user
    @Transactional(readOnly = true)
    public List<ActivityLogResponseDto> getUserActivities(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found");
        }

        return activityLogRepository
                .findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Application Details: retrieve activities for one application
    @Transactional(readOnly = true)
    public List<ActivityLogResponseDto> getApplicationActivities(
            Long userId,
            Long applicationId) {

        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found");
        }

        return activityLogRepository
                .findByUserIdAndApplication_IdOrderByCreatedAtDesc(
                        userId,
                        applicationId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private void validateActivity(
            String action,
            String entityType,
            Long entityId) {

        if (action == null ||
                action.isBlank() ||
                action.length() > 100) {

            throw new IllegalArgumentException(
                    "Invalid activity action");
        }

        if (entityType != null &&
                (entityType.isBlank() || entityType.length() > 50)) {

            throw new IllegalArgumentException(
                    "Invalid activity entity type");
        }

        if (entityId != null && entityId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid activity entity ID");
        }
    }

    private ActivityLogResponseDto mapToResponse(
            ActivityLog activityLog) {

        ActivityLogResponseDto response =
                activityLogMapper.toResponseDto(activityLog);

        response.setUserId(activityLog.getUser().getId());

        return response;
    }
}
