package com.petadoption.application;

import com.petadoption.animal.Animal;
import com.petadoption.security.UserAccount;

/** Builds applications in any status, using only transitions the state model allows. */
final class TestApplications {

	private TestApplications() {
	}

	/** An application that is not saved, for unit tests of the state model. */
	static AdoptionApplication inStatus(ApplicationStatus status) {
		return inStatus(new Animal("Luna", "DOG", null, null, null), null, status);
	}

	static AdoptionApplication inStatus(Animal animal, UserAccount applicant, ApplicationStatus status) {
		AdoptionApplication application = new AdoptionApplication(animal, applicant);
		switch (status) {
			case SUBMITTED -> {
				// A new application is already Submitted.
			}
			case IN_REVIEW -> application.changeStatus(ApplicationStatus.IN_REVIEW, "Review started");
			case APPROVED -> {
				application.changeStatus(ApplicationStatus.IN_REVIEW, "Review started");
				application.changeStatus(ApplicationStatus.APPROVED, "Home check passed");
			}
			case REJECTED -> {
				application.changeStatus(ApplicationStatus.IN_REVIEW, "Review started");
				application.changeStatus(ApplicationStatus.REJECTED, "No garden for a large dog");
			}
			case FINALIZED -> {
				application.changeStatus(ApplicationStatus.IN_REVIEW, "Review started");
				application.changeStatus(ApplicationStatus.APPROVED, "Home check passed");
				application.changeStatus(ApplicationStatus.FINALIZED, "Adoption completed");
			}
			case WITHDRAWN -> application.changeStatus(ApplicationStatus.WITHDRAWN, "Changed my mind");
			case CLOSED -> application.changeStatus(ApplicationStatus.CLOSED, "animal placed");
		}
		return application;
	}

}
