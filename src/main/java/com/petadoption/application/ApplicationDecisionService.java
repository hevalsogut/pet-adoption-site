package com.petadoption.application;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.animal.AnimalStatus;
import com.petadoption.history.StatusHistoryService;

@Service
public class ApplicationDecisionService {

	private final AdoptionApplicationRepository applications;
	private final AnimalRepository animals;
	private final StatusHistoryService history;

	public ApplicationDecisionService(AdoptionApplicationRepository applications, AnimalRepository animals,
			StatusHistoryService history) {
		this.applications = applications;
		this.animals = animals;
		this.history = history;
	}

	@Transactional
	public AdoptionApplication approve(Long id, String reason) {
		AdoptionApplication application = findForDecision(id);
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
