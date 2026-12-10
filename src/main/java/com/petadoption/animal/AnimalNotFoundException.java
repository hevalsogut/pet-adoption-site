package com.petadoption.animal;

/** No animal has the requested id. The API answers 404. */
public class AnimalNotFoundException extends RuntimeException {

	public AnimalNotFoundException(Long id) {
		super("Animal " + id + " was not found.");
	}

}
