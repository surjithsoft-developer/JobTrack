
package com.jobtrack.dto.request;

import jakarta.validation.constraints.NotBlank;

public class ApplicationStatusUpdateRequestDto {

    @NotBlank(message = "Application status is required")
    private String status;

    public ApplicationStatusUpdateRequestDto() {
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
