package com.petadoption.application;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.petadoption.animal.AnimalStatus;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * A Manager finalizes an Approved application (FR-06, PET-43). Closing the other open applications for
 * the animal is PET-44. The request has no body, so the role rule can be a {@code @PreAuthorize}.
 */
@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications")
public class ApplicationFinalizationController {

	private final ApplicationFinalizationService finalizations;

	public ApplicationFinalizationController(ApplicationFinalizationService finalizations) {
		this.finalizations = finalizations;
	}

	@PostMapping("/{id}/finalize")
	@PreAuthorize("hasRole('MANAGER')")
	@Operation(summary = "Finalize an Approved application (Manager). The animal becomes Adopted.")
	@ApiResponse(responseCode = "200", description = "The application is Finalized and the animal Adopted")
	@ApiResponse(responseCode = "403", description = "Role is not Manager")
	@ApiResponse(responseCode = "404", description = "No application has this id")
	@ApiResponse(responseCode = "409",
			description = "The application is not Approved or the animal is not On Hold; nothing is changed")
	public FinalizationResponse finalizeApplication(@PathVariable("id") Long id) {
		return FinalizationResponse.from(finalizations.finalizeApplication(id));
	}

	public record FinalizationResponse(Long id, ApplicationStatus status, Long animalId, AnimalStatus animalStatus) {

		static FinalizationResponse from(AdoptionApplication application) {
			return new FinalizationResponse(application.getId(), application.getStatus(),
					application.getAnimal().getId(), application.getAnimal().getStatus());
		}

	}

}
