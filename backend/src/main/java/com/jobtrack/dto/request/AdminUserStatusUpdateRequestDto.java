
package com.jobtrack.dto.request;

import jakarta.validation.constraints.NotNull;

public class AdminUserStatusUpdateRequestDto {

    @NotNull(message = "Account status is required")
    private Boolean active;

    public AdminUserStatusUpdateRequestDto() {
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
