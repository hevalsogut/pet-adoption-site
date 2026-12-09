package com.petadoption.animal;

/**
 * Availability of an animal, from the animal state model (docs/models/animal-state.puml).
 * Stored by name; the pet_status_valid constraint in V2 must list the same values.
 */
public enum AnimalStatus {
	AVAILABLE,
	ON_HOLD,
	ADOPTED,
	UNAVAILABLE
}
