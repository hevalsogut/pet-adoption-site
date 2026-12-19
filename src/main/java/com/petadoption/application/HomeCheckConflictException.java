package com.petadoption.application;

/** A home check cannot be recorded or does not allow the requested approval. */
public class HomeCheckConflictException extends RuntimeException {

	public HomeCheckConflictException(String message) {
		super(message);
	}

}
