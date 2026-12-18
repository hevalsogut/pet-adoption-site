package com.petadoption.application;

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
