package com.petadoption.application;

import java.util.List;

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

	/** The reason stored on the finalized application and the adopted animal. */
	public static final String FINALIZED_REASON = "Adoption completed";

	/** The reason stored on every other open application for the animal (FR-06, CR-3). */
	public static final String CLOSED_REASON = "animal placed";

	/**
	 * A Manager finalizes an Approved application (FR-06, PET-43, PET-44). In one transaction the
	 * application becomes Finalized, its animal Adopted, and every other open application for the animal
	 * (Submitted, In Review or Approved) Closed with the reason "animal placed". Each change gets a
	 * history entry with the signed-in Manager as actor. A second finalization writes only its separate audit event.
	 * <p>
	 * Lock order (architecture decision D1): the animal row first, then all applications for the animal
	 * in id order. Approval uses the same order, so "finalize A" and "approve B" for one animal run one
	 * after the other instead of deadlocking, and two finalizations for one animal do too.
	 *
	 * @throws ResponseStatusException 404 if no application has this id
	 * @throws FinalizationAlreadyCompletedException if the animal already has a finalized application
	 * @throws InvalidApplicationStatusTransitionException if the application is not Approved
	 * @throws com.petadoption.animal.InvalidAnimalStatusTransitionException if the animal is not On Hold
	 */
	@Transactional(noRollbackFor = FinalizationAlreadyCompletedException.class)
	public AdoptionApplication finalizeApplication(Long id) {
		Long animalId = applications.findAnimalIdById(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		Animal animal = animals.findByIdForUpdate(animalId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		List<AdoptionApplication> forAnimal = applications.findByAnimalIdForUpdate(animalId);
		AdoptionApplication application = forAnimal.stream()
			.filter(candidate -> candidate.getId().equals(id))
			.findFirst()
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

		rejectIfAlreadyPlaced(application, forAnimal);

		history.changeApplicationStatus(application, ApplicationStatus.FINALIZED, FINALIZED_REASON);
		history.changeAnimalStatus(animal, AnimalStatus.ADOPTED, FINALIZED_REASON);
		for (AdoptionApplication other : forAnimal) {
			if (other != application && other.getStatus().isOpen()) {
				history.changeApplicationStatus(other, ApplicationStatus.CLOSED, CLOSED_REASON);
			}
		}
		return application;
	}

	/** Checks the locked rows before any status changes. This refusal commits only the audit row. */
	private void rejectIfAlreadyPlaced(AdoptionApplication attempted, List<AdoptionApplication> forAnimal) {
		if (forAnimal.stream().anyMatch(candidate -> candidate.getStatus() == ApplicationStatus.FINALIZED)) {
			FinalizationAlreadyCompletedException refusal = new FinalizationAlreadyCompletedException();
			history.recordRejectedFinalization(attempted.getId(), refusal.getMessage());
			throw refusal;
		}
	}

}
