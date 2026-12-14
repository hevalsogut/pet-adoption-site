package com.petadoption.application;

/** The application state model does not allow the requested status change. The API answers 409. */
public class InvalidApplicationStatusTransitionException extends RuntimeException {

	public InvalidApplicationStatusTransitionException(ApplicationStatus from, ApplicationStatus to) {
		super("An application cannot change from " + from + " to " + to + ".");
	}

}
