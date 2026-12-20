package com.petadoption.history;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalStatus;
import com.petadoption.application.AdoptionApplication;
import com.petadoption.application.ApplicationStatus;
import com.petadoption.security.SignedInUser;
import com.petadoption.security.UserAccount;

/**
 * Changes a status and records the change in the history (FR-08). Use it for every status change of
 * an animal or an application, so none is missed.
 * <p>
 * Every method joins the caller's transaction and refuses to run without one. The change and its
 * history entry are therefore committed or rolled back together: a forbidden change throws before
 * anything is written, and if the caller's operation fails later, the entry disappears with it. The
 * actor is the signed-in user; without one nothing changes.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class StatusHistoryService {

	private final StatusChangeRepository changes;

	private final SignedInUser signedInUser;
	private final JdbcTemplate jdbc;

	public StatusHistoryService(StatusChangeRepository changes, SignedInUser signedInUser, JdbcTemplate jdbc) {
		this.changes = changes;
		this.signedInUser = signedInUser;
		this.jdbc = jdbc;
	}

	/**
	 * Changes the animal's status and records it.
	 *
	 * @throws com.petadoption.animal.InvalidAnimalStatusTransitionException if the state model forbids it
	 */
	public void changeAnimalStatus(Animal animal, AnimalStatus newStatus, String reason) {
		UserAccount actor = signedInUser.account();
		AnimalStatus previous = animal.getStatus();
		animal.changeStatus(newStatus, reason);
		changes.save(StatusChange.ofAnimal(animal, previous, newStatus, actor, reason));
	}

	/**
	 * Changes the application's status and records it.
	 *
	 * @throws com.petadoption.application.InvalidApplicationStatusTransitionException if the state model
	 * forbids it
	 */
	public void changeApplicationStatus(AdoptionApplication application, ApplicationStatus newStatus,
			String reason) {
		UserAccount actor = signedInUser.account();
		ApplicationStatus previous = application.getStatus();
		application.changeStatus(newStatus, reason);
		changes.save(StatusChange.ofApplication(application, previous, newStatus, actor, reason));
	}

	/** Records a refused second finalization separately from committed status changes (FR-08). */
	public void recordRejectedFinalization(Long applicationId, String reason) {
		jdbc.update("""
				INSERT INTO finalization_rejection (application_id, actor_id, reason)
				VALUES (?, ?, ?)
				""", applicationId, signedInUser.account().getId(), reason);
	}

	/**
	 * Records that the signed-in user has just submitted the application, as its first entry (no
	 * previous status). The application must already be saved.
	 */
	public void recordApplicationSubmitted(AdoptionApplication application) {
		if (application.getId() == null) {
			throw new IllegalArgumentException("Save the application before recording its submission.");
		}
		UserAccount actor = signedInUser.account();
		changes.save(StatusChange.ofApplication(application, null, application.getStatus(), actor, null));
	}

}
