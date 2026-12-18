package com.petadoption.application;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalNotFoundException;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.animal.AnimalStatus;
import com.petadoption.history.StatusHistoryService;
import com.petadoption.security.SignedInUser;
import com.petadoption.security.UserAccount;

@Service
public class ApplicationService {

	private final AnimalRepository animals;

	private final AdoptionApplicationRepository applications;

	private final StatusHistoryService statusHistory;

	private final SignedInUser signedInUser;

	public ApplicationService(AnimalRepository animals, AdoptionApplicationRepository applications,
			StatusHistoryService statusHistory, SignedInUser signedInUser) {
		this.animals = animals;
		this.applications = applications;
		this.statusHistory = statusHistory;
		this.signedInUser = signedInUser;
	}

	/**
	 * The signed-in applicant applies for an Available animal (FR-03, CR-1). The new application is
	 * Submitted, and its submission is recorded in the status history in the same transaction.
	 * <p>
	 * The animal row stays locked until the transaction ends. Submissions for the same animal therefore
	 * run one after the other, so the duplicate check cannot be passed twice at the same time, and the
	 * animal cannot leave Available between the check and the save.
	 *
	 * @throws AnimalNotFoundException if no animal has this id
	 * @throws AnimalNotAvailableException if the animal is not Available
	 * @throws DuplicateOpenApplicationException if the applicant already has an open application for it
	 */
	@Transactional
	public AdoptionApplication submit(Long animalId) {
		UserAccount applicant = signedInUser.account();
		Animal animal = animals.findByIdForUpdate(animalId).orElseThrow(() -> new AnimalNotFoundException(animalId));
		if (animal.getStatus() != AnimalStatus.AVAILABLE) {
			throw new AnimalNotAvailableException(animalId);
		}
		if (applications.existsByAnimalIdAndApplicantIdAndStatusIn(animalId, applicant.getId(),
				ApplicationStatus.openStatuses())) {
			throw new DuplicateOpenApplicationException(animalId);
		}
		AdoptionApplication application = applications.save(new AdoptionApplication(animal, applicant));
		statusHistory.recordApplicationSubmitted(application);
		return application;
	}

	/**
	 * The signed-in applicant withdraws their own application, with a reason (FR-04). The state model
	 * allows this only from Submitted and In Review. The change and its history entry are saved in one
	 * transaction; the animal does not change.
	 * <p>
	 * The application row stays locked until the transaction ends, so a withdrawal and a review decision
	 * on the same application run one after the other and the second one sees the first one's result.
	 * Ownership is checked before the state, so another applicant cannot learn the application's state.
	 *
	 * @throws ResponseStatusException 404 if no application has this id or it belongs to another applicant
	 * @throws InvalidApplicationStatusTransitionException if the state model does not allow the withdrawal
	 */
	@Transactional
	public AdoptionApplication withdraw(Long id, String reason) {
		UserAccount applicant = signedInUser.account();
		AdoptionApplication application = applications.findByIdForUpdate(id)
			.filter(found -> found.getApplicant().getId().equals(applicant.getId()))
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		statusHistory.changeApplicationStatus(application, ApplicationStatus.WITHDRAWN, reason);
		return application;
	}

}
