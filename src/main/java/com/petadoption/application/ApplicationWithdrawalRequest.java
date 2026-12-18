package com.petadoption.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Why the applicant withdraws their application (FR-04). Stored as the status reason and in the history. */
public record ApplicationWithdrawalRequest(
		@NotBlank(message = "is required")
		@Size(max = 500, message = "must be at most 500 characters")
		String reason) {
}
