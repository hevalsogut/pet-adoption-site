package com.petadoption.application;

/**
 * The applicant already has an open application (Submitted, In Review or Approved) for this animal
 * (FR-03). The API answers 409.
 */
public class DuplicateOpenApplicationException extends RuntimeException {

	public DuplicateOpenApplicationException(Long animalId) {
		super("You already have an open application for animal " + animalId + ".");
	}

}
