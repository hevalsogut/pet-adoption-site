package com.petadoption.animal;

/** Builds animals in any status, using only transitions the state model allows. */
final class TestAnimals {

	private TestAnimals() {
	}

	static Animal inStatus(String name, AnimalStatus status) {
		Animal animal = new Animal(name, "DOG", null, null, null);
		switch (status) {
			case AVAILABLE -> {
				// A new animal is already Available.
			}
			case ON_HOLD -> animal.changeStatus(AnimalStatus.ON_HOLD, "Application approved");
			case ADOPTED -> {
				animal.changeStatus(AnimalStatus.ON_HOLD, "Application approved");
				animal.changeStatus(AnimalStatus.ADOPTED, "Application finalized");
			}
			case UNAVAILABLE -> animal.changeStatus(AnimalStatus.UNAVAILABLE, "Veterinarian request");
		}
		return animal;
	}

}
