package com.petadoption.animal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.petadoption.history.StatusHistoryService;

@Service
public class AnimalService {

	private final AnimalRepository animalRepository;

	private final StatusHistoryService statusHistory;

	public AnimalService(AnimalRepository animalRepository, StatusHistoryService statusHistory) {
		this.animalRepository = animalRepository;
		this.statusHistory = statusHistory;
	}

	/** Creates an animal. It starts as Available (FR-01). */
	@Transactional
	public Animal create(AnimalRequest request) {
		Animal animal = new Animal(request.name(), request.species(), request.breed(), request.age(),
				request.description());
		return animalRepository.save(animal);
	}

	/** Replaces the animal's details. The status is not changed here. */
	@Transactional
	public Animal update(Long id, AnimalRequest request) {
		Animal animal = findForUpdate(id);
		animal.setName(request.name());
		animal.setSpecies(request.species());
		animal.setBreed(request.breed());
		animal.setAge(request.age());
		animal.setDescription(request.description());
		return animal;
	}

	/**
	 * Takes an Available animal off the list, for example at a veterinarian's request (FR-02). The change
	 * is recorded in the status history with the signed-in user (FR-08).
	 */
	@Transactional
	public Animal markUnavailable(Long id, String reason) {
		Animal animal = findForUpdate(id);
		statusHistory.changeAnimalStatus(animal, AnimalStatus.UNAVAILABLE, reason);
		return animal;
	}

	/** Makes an Unavailable animal Available again (FR-02), and records it in the status history. */
	@Transactional
	public Animal restoreAvailability(Long id, String reason) {
		Animal animal = findForUpdate(id);
		statusHistory.changeAnimalStatus(animal, AnimalStatus.AVAILABLE, reason);
		return animal;
	}

	private Animal findForUpdate(Long id) {
		return animalRepository.findByIdForUpdate(id).orElseThrow(() -> new AnimalNotFoundException(id));
	}

}
