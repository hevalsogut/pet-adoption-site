package com.petadoption.application;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Applicants apply for animals (FR-03). The role rule is in SecurityConfig, so a forbidden user gets
 * 403 before the body is validated.
 */
@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications")
public class ApplicationController {

	private final ApplicationService applicationService;

	public ApplicationController(ApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@PostMapping
	@Operation(summary = "Apply for an Available animal (Applicant). The application starts as Submitted.")
	@ApiResponse(responseCode = "201", description = "Created")
	@ApiResponse(responseCode = "400", description = "animalId is missing; nothing is saved")
	@ApiResponse(responseCode = "403", description = "Role is not Applicant")
	@ApiResponse(responseCode = "404", description = "No animal has this id")
	@ApiResponse(responseCode = "409",
			description = "The animal is not Available, or you already have an open application for it; nothing is saved")
	public ResponseEntity<ApplicationResponse> submit(@Valid @RequestBody ApplicationRequest request) {
		AdoptionApplication application = applicationService.submit(request.animalId());
		return ResponseEntity.status(HttpStatus.CREATED).body(ApplicationResponse.from(application));
	}

}
