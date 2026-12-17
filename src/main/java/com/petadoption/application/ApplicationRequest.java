package com.petadoption.application;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Body for submitting an application. The applicant is the signed-in user, never a field of the body. */
public record ApplicationRequest(
		@Schema(example = "1")
		@NotNull(message = "is required")
		Long animalId) {
}
