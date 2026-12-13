package com.petadoption.animal;

/** The animal state model does not allow the requested status change. The API answers 409. */
public class InvalidAnimalStatusTransitionException extends RuntimeException {

	public InvalidAnimalStatusTransitionException(AnimalStatus from, AnimalStatus to) {
		super("An animal cannot change from " + from + " to " + to + ".");
	}

}
