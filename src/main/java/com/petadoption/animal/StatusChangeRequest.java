package com.petadoption.animal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body for marking an animal unavailable or restoring it. The limit matches the pet table. */
public record StatusChangeRequest(
		@Schema(example = "Veterinarian request: recovering from surgery")
		@NotBlank(message = "is required")
		@Size(max = 500, message = "must be at most 500 characters")
		String reason) {
}
