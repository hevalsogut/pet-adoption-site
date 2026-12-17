package com.petadoption.application;

import java.time.LocalDateTime;

/** An application as the API returns it to its applicant. */
public record ApplicationResponse(
		Long id,
		Long animalId,
		ApplicationStatus status,
		LocalDateTime submittedAt) {

	static ApplicationResponse from(AdoptionApplication application) {
		return new ApplicationResponse(application.getId(), application.getAnimal().getId(),
				application.getStatus(), application.getSubmittedAt());
	}

}
