package com.petadoption.application;

import java.time.LocalDateTime;

/**
 * An application as the API returns it. statusReason says why the application has its current status,
 * for example the closing reason "animal placed"; it is null while the application is Submitted.
 */
public record ApplicationResponse(
		Long id,
		Long animalId,
		ApplicationStatus status,
		String statusReason,
		LocalDateTime submittedAt) {

	static ApplicationResponse from(AdoptionApplication application) {
		return new ApplicationResponse(application.getId(), application.getAnimal().getId(),
				application.getStatus(), application.getStatusReason(), application.getSubmittedAt());
	}

}
