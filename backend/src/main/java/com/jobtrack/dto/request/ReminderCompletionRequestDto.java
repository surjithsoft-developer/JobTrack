
package com.jobtrack.dto.request;

import jakarta.validation.constraints.NotNull;

public class ReminderCompletionRequestDto {

    @NotNull(message = "Completion status is required")
    private Boolean completed;

    public ReminderCompletionRequestDto() {
    }

    public Boolean getCompleted() {
        return completed;
    }

    public void setCompleted(Boolean completed) {
        this.completed = completed;
    }
}
