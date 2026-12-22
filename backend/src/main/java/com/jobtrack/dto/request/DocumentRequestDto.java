
package com.jobtrack.dto.request;

import jakarta.validation.constraints.Size;

public class DocumentRequestDto {

	
	
    private Long applicationId;

    @Size(max = 255)
    private String description;

    public DocumentRequestDto() {
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
