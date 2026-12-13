package com.petadoption.animal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Body for creating or editing an animal. Status is not part of it: a new animal is always
 * Available, and status changes follow the state model (AnimalStatus). Limits match the pet table.
 */
public record AnimalRequest(
		@Schema(example = "Luna")
		@NotBlank(message = "is required")
		@Size(max = 100, message = "must be at most 100 characters")
		String name,

		@Schema(example = "DOG")
		@NotBlank(message = "is required")
		@Size(max = 50, message = "must be at most 50 characters")
		String species,

		@Schema(example = "Kangal")
		@Size(max = 100, message = "must be at most 100 characters")
		String breed,

		@Schema(description = "Age in years", example = "3")
		@PositiveOrZero(message = "must be 0 or more")
		Integer age,

		@Schema(example = "Calm, good with children.")
		@Size(max = 2000, message = "must be at most 2000 characters")
		String description) {
}
