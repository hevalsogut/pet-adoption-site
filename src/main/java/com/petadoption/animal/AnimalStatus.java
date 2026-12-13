package com.petadoption.animal;

/**
 * Availability of an animal, with the transitions allowed by the animal state model
 * (docs/models/animal-state.puml). Stored by name; the pet_status_valid constraint in V3 must
 * list the same values.
 */
public enum AnimalStatus {
	AVAILABLE,
	ON_HOLD,
	ADOPTED,
	UNAVAILABLE;

	/**
	 * Whether the state model allows a change from this status to the given one. Staying in the same
	 * status is not a transition. Releasing a hold is not allowed until OQ-4 is decided.
	 */
	public boolean canChangeTo(AnimalStatus newStatus) {
		return switch (this) {
			case AVAILABLE -> newStatus == ON_HOLD || newStatus == UNAVAILABLE;
			case ON_HOLD -> newStatus == ADOPTED;
			case UNAVAILABLE -> newStatus == AVAILABLE;
			case ADOPTED -> false;
		};
	}

}
