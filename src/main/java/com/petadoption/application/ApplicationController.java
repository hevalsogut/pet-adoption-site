package com.petadoption.application;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Applicants apply for animals (FR-03) and see their own applications (FR-04). The role rule for
 * submitting is in SecurityConfig, so a forbidden user gets 403 before the body is validated.
 */
@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications")
public class ApplicationController {

	private final ApplicationService applicationService;

	private final ApplicationQueryService applicationQueries;

	public ApplicationController(ApplicationService applicationService, ApplicationQueryService applicationQueries) {
		this.applicationService = applicationService;
		this.applicationQueries = applicationQueries;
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

	@GetMapping("/mine")
	@PreAuthorize("hasRole('APPLICANT')")
	@Operation(summary = "List your own applications, newest first, with status and any closing reason (Applicant)")
	@ApiResponse(responseCode = "200", description = "Your applications; an empty list if you have none")
	@ApiResponse(responseCode = "403", description = "Role is not Applicant")
	public List<ApplicationResponse> mine() {
		return applicationQueries.mine();
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('APPLICANT', 'STAFF', 'MANAGER')")
	@Operation(summary = "Get one application. Applicants can only get their own.")
	@ApiResponse(responseCode = "200", description = "The application with its status and any reason")
	@ApiResponse(responseCode = "404", description = "No application has this id, or it belongs to another applicant")
	public ApplicationResponse get(@PathVariable("id") Long id) {
		return applicationQueries.get(id);
	}

}
