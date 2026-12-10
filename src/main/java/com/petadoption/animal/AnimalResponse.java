package com.petadoption.animal;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

/** An animal as the API returns it. Empty optional fields are left out of the JSON. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnimalResponse(
		Long id,
		String name,
		String species,
		String breed,
		Integer age,
		String description,
		AnimalStatus status,
		LocalDateTime createdAt) {

	static AnimalResponse from(Animal animal) {
		return new AnimalResponse(animal.getId(), animal.getName(), animal.getSpecies(), animal.getBreed(),
				animal.getAge(), animal.getDescription(), animal.getStatus(), animal.getCreatedAt());
	}

}
