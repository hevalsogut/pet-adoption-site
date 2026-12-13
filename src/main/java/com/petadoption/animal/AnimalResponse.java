package com.petadoption.animal;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * An animal as the API returns it. Empty optional fields are left out of the JSON.
 * The status reason can hold health details, so only Staff and Managers get it.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnimalResponse(
		Long id,
		String name,
		String species,
		String breed,
		Integer age,
		String description,
		AnimalStatus status,
		String statusReason,
		LocalDateTime createdAt) {

	static AnimalResponse forStaff(Animal animal) {
		return from(animal, animal.getStatusReason());
	}

	static AnimalResponse forApplicant(Animal animal) {
		return from(animal, null);
	}

	private static AnimalResponse from(Animal animal, String statusReason) {
		return new AnimalResponse(animal.getId(), animal.getName(), animal.getSpecies(), animal.getBreed(),
				animal.getAge(), animal.getDescription(), animal.getStatus(), statusReason,
				animal.getCreatedAt());
	}

}
