package com.petadoption.application;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Staff and Managers start the review of an application (FR-05). Approving and rejecting are PET-41
 * and PET-42. The request has no body, so the role rule can be a {@code @PreAuthorize}.
 */
@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications")
public class ApplicationReviewController {

	private final ApplicationReviewService reviews;

	public ApplicationReviewController(ApplicationReviewService reviews) {
		this.reviews = reviews;
	}

	@PostMapping("/{id}/review")
	@PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
	@Operation(summary = "Move a Submitted application to In Review (Staff, Manager).")
	@ApiResponse(responseCode = "200", description = "The application is In Review")
	@ApiResponse(responseCode = "403", description = "Role is not Staff or Manager")
	@ApiResponse(responseCode = "404", description = "No application has this id")
	@ApiResponse(responseCode = "409", description = "The application is not Submitted; nothing is changed")
	public ReviewResponse startReview(@PathVariable("id") Long id) {
		return ReviewResponse.from(reviews.startReview(id));
	}

	public record ReviewResponse(Long id, ApplicationStatus status) {

		static ReviewResponse from(AdoptionApplication application) {
			return new ReviewResponse(application.getId(), application.getStatus());
		}

	}

}
