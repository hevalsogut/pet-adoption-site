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
public class ApplicationFinalizationService {

	private final AdoptionApplicationRepository applications;

	private final AnimalRepository animals;

	private final StatusHistoryService history;

	public ApplicationFinalizationService(AdoptionApplicationRepository applications, AnimalRepository animals,
			StatusHistoryService history) {
		this.applications = applications;
		this.animals = animals;
		this.history = history;
	}

	/**
	 * A Manager finalizes an Approved application (FR-06, PET-43). The application becomes Finalized and
	 * its animal Adopted. Both changes and their history entries, with the signed-in Manager as actor,
	 * are saved in one transaction: if either change is not allowed, nothing is saved.
	 * <p>
	 * The application row and then the animal row stay locked until the transaction ends, in the same
	 * order as approval, so two finalizations of the same application run one after the other and the
	 * second gets 409.
	 *
	 * @throws ResponseStatusException 404 if no application has this id
	 * @throws InvalidApplicationStatusTransitionException if the application is not Approved
	 * @throws com.petadoption.animal.InvalidAnimalStatusTransitionException if the animal is not On Hold
	 */
	@Transactional
	public AdoptionApplication finalizeApplication(Long id) {
		AdoptionApplication application = applications.findByIdForUpdate(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		Animal animal = animals.findByIdForUpdate(application.getAnimal().getId())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

		history.changeApplicationStatus(application, ApplicationStatus.FINALIZED, null);
		history.changeAnimalStatus(animal, AnimalStatus.ADOPTED, null);
		return application;
	}

}
