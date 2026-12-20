package com.petadoption.application;

/** A placement already exists for the animal, so another finalization was refused (FR-07). */
public class FinalizationAlreadyCompletedException extends RuntimeException {

	public FinalizationAlreadyCompletedException() {
		super("This animal already has a finalized application.");
	}

}
