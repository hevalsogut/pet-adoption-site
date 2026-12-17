package com.petadoption.application;

/** Applications are only accepted for an Available animal (FR-03). The API answers 409. */
public class AnimalNotAvailableException extends RuntimeException {

	public AnimalNotAvailableException(Long animalId) {
		super("Animal " + animalId + " is not available for adoption.");
	}

}
