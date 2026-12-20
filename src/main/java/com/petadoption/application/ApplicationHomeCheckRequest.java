package com.petadoption.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ApplicationHomeCheckRequest(
		@NotNull(message = "is required")
		@Pattern(regexp = "PASSED|FAILED", message = "must be PASSED or FAILED")
		String result,
		@NotBlank(message = "is required")
		@Size(max = 500, message = "must be at most 500 characters")
		String note) {
}
