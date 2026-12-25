package com.petadoption.application;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * An application as the API returns it. The status reason can be null. Home check details are
 * included only in responses explicitly authorized for Staff or Managers.
 */
public record ApplicationResponse(
		Long id,
		Long animalId,
		ApplicationStatus status,
		String statusReason,
		LocalDateTime submittedAt,
		@JsonInclude(JsonInclude.Include.NON_NULL) HomeCheckDetails homeCheck) {

	static ApplicationResponse from(AdoptionApplication application) {
		return from(application, false);
	}

	static ApplicationResponse from(AdoptionApplication application, boolean includeHomeCheck) {
		HomeCheckDetails homeCheck = null;
		if (includeHomeCheck && application.getHomeCheckResult() != null) {
			homeCheck = new HomeCheckDetails(application.getHomeCheckResult(), application.getHomeCheckNote(),
					application.getHomeCheckRecordedBy().getUsername(), application.getHomeCheckRecordedAt());
		}
		return new ApplicationResponse(application.getId(), application.getAnimal().getId(),
				application.getStatus(), application.getStatusReason(), application.getSubmittedAt(), homeCheck);
	}

	public record HomeCheckDetails(HomeCheckResult result, String note, String recordedBy, LocalDateTime recordedAt) {
	}

}
