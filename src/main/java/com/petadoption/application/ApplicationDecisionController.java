package com.petadoption.application;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class ApplicationDecisionController {

	private final ApplicationDecisionService decisions;

	public ApplicationDecisionController(ApplicationDecisionService decisions) {
		this.decisions = decisions;
	}

	@PutMapping("/{id}/home-check")
	@Operation(summary = "Record or replace the home check for an application in review (Staff or Manager)")
	@ApiResponse(responseCode = "200", description = "Home check saved. The application status is unchanged")
	@ApiResponse(responseCode = "400", description = "Invalid or missing result or note")
	@ApiResponse(responseCode = "403", description = "Role is neither Staff nor Manager")
	@ApiResponse(responseCode = "404", description = "No application has this id")
	@ApiResponse(responseCode = "409", description = "The application is not In Review")
	public ApplicationResponse recordHomeCheck(@PathVariable("id") Long id,
			@Valid @RequestBody ApplicationHomeCheckRequest request) {
		return decisions.recordHomeCheck(id, HomeCheckResult.valueOf(request.result()), request.note());
	}

	@PostMapping("/{id}/approve")
	public DecisionResponse approve(@PathVariable("id") Long id, @Valid @RequestBody ApplicationDecisionRequest request) {
		return DecisionResponse.from(decisions.approve(id, request.reason()));
	}

	@PostMapping("/{id}/reject")
	public DecisionResponse reject(@PathVariable("id") Long id, @Valid @RequestBody ApplicationDecisionRequest request) {
		return DecisionResponse.from(decisions.reject(id, request.reason()));
	}

	public record DecisionResponse(Long id, ApplicationStatus status, String statusReason) {

		static DecisionResponse from(AdoptionApplication application) {
			return new DecisionResponse(application.getId(), application.getStatus(), application.getStatusReason());
		}

	}

}
