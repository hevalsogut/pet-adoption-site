package com.petadoption.animal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnimalService {

	private final AnimalRepository animalRepository;

	public AnimalService(AnimalRepository animalRepository) {
		this.animalRepository = animalRepository;
	}

	/** Creates an animal. It starts as Available (FR-01). */
	@Transactional
	public Animal create(AnimalRequest request) {
		Animal animal = new Animal(request.name(), request.species(), request.breed(), request.age(),
				request.description());
		return animalRepository.save(animal);
	}

	/** Replaces the animal's details. The status is not changed here; see PET-34. */
	@Transactional
	public Animal update(Long id, AnimalRequest request) {
		Animal animal = animalRepository.findById(id).orElseThrow(() -> new AnimalNotFoundException(id));
		animal.setName(request.name());
		animal.setSpecies(request.species());
		animal.setBreed(request.breed());
		animal.setAge(request.age());
		animal.setDescription(request.description());
		return animal;
	}

}
