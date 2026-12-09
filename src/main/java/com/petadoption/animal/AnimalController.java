package com.petadoption.animal;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Staff and Managers create and edit animals (FR-01). The role rule for these writes is in
 * SecurityConfig, so a forbidden user gets 403 before the body is validated.
 * PET-33 adds the GET endpoints under the same path.
 */
@RestController
@RequestMapping("/api/animals")
@Tag(name = "Animals")
public class AnimalController {

	private final AnimalService animalService;

	public AnimalController(AnimalService animalService) {
		this.animalService = animalService;
	}

	@PostMapping
	@Operation(summary = "Create an animal (Staff, Manager). It starts as Available.")
	@ApiResponse(responseCode = "201", description = "Created")
	@ApiResponse(responseCode = "400", description = "Invalid input; nothing is saved")
	@ApiResponse(responseCode = "403", description = "Role is not Staff or Manager")
	public ResponseEntity<AnimalResponse> create(@Valid @RequestBody AnimalRequest request) {
		Animal animal = animalService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
			.path("/{id}")
			.buildAndExpand(animal.getId())
			.toUri();
		return ResponseEntity.created(location).body(AnimalResponse.from(animal));
	}

	@PutMapping("/{id}")
	@Operation(summary = "Edit an animal's details (Staff, Manager). The status does not change.")
	@ApiResponse(responseCode = "200", description = "Updated")
	@ApiResponse(responseCode = "400", description = "Invalid input; nothing is changed")
	@ApiResponse(responseCode = "403", description = "Role is not Staff or Manager")
	@ApiResponse(responseCode = "404", description = "No animal has this id")
	public AnimalResponse update(@PathVariable Long id, @Valid @RequestBody AnimalRequest request) {
		return AnimalResponse.from(animalService.update(id, request));
	}

}
