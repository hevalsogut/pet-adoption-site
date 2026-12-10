package com.petadoption.animal;

import java.util.List;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/animals")
@PreAuthorize("hasAnyRole('APPLICANT', 'STAFF', 'MANAGER')")
public class AnimalBrowseController {

	private final AnimalRepository animalRepository;

	public AnimalBrowseController(AnimalRepository animalRepository) {
		this.animalRepository = animalRepository;
	}

	@GetMapping
	public List<AnimalResponse> list(
			@RequestParam(name = "status", required = false) AnimalStatus status,
			Authentication authentication) {
		if (!canSeeAllStatuses(authentication)) {
			if (status != null && status != AnimalStatus.AVAILABLE) {
				return List.of();
			}
			status = AnimalStatus.AVAILABLE;
		}

		List<Animal> animals = status == null
				? animalRepository.findAll()
				: animalRepository.findByStatus(status);
		return animals.stream().map(AnimalResponse::from).toList();
	}

	@GetMapping("/{id}")
	public ResponseEntity<AnimalResponse> get(@PathVariable("id") Long id, Authentication authentication) {
		Optional<Animal> animal = canSeeAllStatuses(authentication)
				? animalRepository.findById(id)
				: animalRepository.findByIdAndStatus(id, AnimalStatus.AVAILABLE);
		return ResponseEntity.of(animal.map(AnimalResponse::from));
	}

	private boolean canSeeAllStatuses(Authentication authentication) {
		return authentication.getAuthorities().stream()
				.anyMatch(authority -> "ROLE_STAFF".equals(authority.getAuthority())
						|| "ROLE_MANAGER".equals(authority.getAuthority()));
	}

}
