
package com.jobtrack.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class InterviewStatusUpdateRequestDto {

    @NotBlank(message = "Interview status is required")
    @Pattern(
        regexp = "^(COMPLETED|CANCELLED)$",
        message = "Interview status must be COMPLETED or CANCELLED"
    )
    private String status;

    public InterviewStatusUpdateRequestDto() {
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
