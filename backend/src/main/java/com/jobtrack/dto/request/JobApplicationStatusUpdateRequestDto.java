
package com.jobtrack.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class JobApplicationStatusUpdateRequestDto {

	@NotBlank(message = "Status is required")
	@Pattern(regexp = "APPLIED|INTERVIEW|OFFER|REJECTED", message = "Invalid application status")
	private String status;

	public JobApplicationStatusUpdateRequestDto() {
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}
}
