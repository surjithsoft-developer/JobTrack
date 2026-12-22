
package com.jobtrack.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReminderRequestDto {

    @NotNull(message = "Application ID is required")
    private Long applicationId;

    @NotBlank(message = "Reminder title is required")
    @Size(max = 255)
    private String title;

    private String description;

    @NotNull(message = "Reminder date and time are required")
    private LocalDateTime reminderAt;

    public ReminderRequestDto() {
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getReminderAt() {
        return reminderAt;
    }

    public void setReminderAt(LocalDateTime reminderAt) {
        this.reminderAt = reminderAt;
    }
}
