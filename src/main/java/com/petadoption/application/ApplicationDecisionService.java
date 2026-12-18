package com.petadoption.application;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.animal.AnimalStatus;
import com.petadoption.history.StatusHistoryService;
import com.petadoption.security.SignedInUser;

@Service
public class ApplicationDecisionService {

	private final AdoptionApplicationRepository applications;
	private final AnimalRepository animals;
	private final StatusHistoryService history;
	private final SignedInUser signedInUser;

	public ApplicationDecisionService(AdoptionApplicationRepository applications, AnimalRepository animals,
			StatusHistoryService history, SignedInUser signedInUser) {
		this.applications = applications;
		this.animals = animals;
		this.history = history;
		this.signedInUser = signedInUser;
	}

	@Transactional
	public ApplicationResponse recordHomeCheck(Long id, HomeCheckResult result, String note) {
		AdoptionApplication application = findForDecision(id);
		if (application.getStatus() != ApplicationStatus.IN_REVIEW) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"A home check can only be recorded for an application in review.");
		}
		application.recordHomeCheck(result, note, signedInUser.account());
		return ApplicationResponse.from(application, true);
	}

	@Transactional
	public AdoptionApplication approve(Long id, String reason) {
		AdoptionApplication application = findForDecision(id);
		if (application.getStatus() == ApplicationStatus.IN_REVIEW
				&& application.getHomeCheckResult() != HomeCheckResult.PASSED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"A passed home check is required before approval.");
		}
		Animal animal = animals.findByIdForUpdate(application.getAnimal().getId())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

		history.changeApplicationStatus(application, ApplicationStatus.APPROVED, reason);
		if (animal.getStatus() != AnimalStatus.ON_HOLD) {
			history.changeAnimalStatus(animal, AnimalStatus.ON_HOLD, reason);
		}
		return application;
	}

	@Transactional
	public AdoptionApplication reject(Long id, String reason) {
		AdoptionApplication application = findForDecision(id);
		history.changeApplicationStatus(application, ApplicationStatus.REJECTED, reason);
		return application;
	}

	private AdoptionApplication findForDecision(Long id) {
		return applications.findByIdForUpdate(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

}
