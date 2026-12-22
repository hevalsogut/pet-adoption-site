package com.petadoption.history;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.petadoption.animal.AnimalRepository;
import com.petadoption.application.AdoptionApplicationRepository;
import com.petadoption.security.Role;
import com.petadoption.security.SignedInUser;
import com.petadoption.security.UserAccount;

@Service
@Transactional(readOnly = true)
public class StatusHistoryReader {

	private final AnimalRepository animals;

	private final AdoptionApplicationRepository applications;

	private final StatusChangeRepository changes;

	private final SignedInUser signedInUser;

	public StatusHistoryReader(AnimalRepository animals, AdoptionApplicationRepository applications,
			StatusChangeRepository changes, SignedInUser signedInUser) {
		this.animals = animals;
		this.applications = applications;
		this.changes = changes;
		this.signedInUser = signedInUser;
	}

	public List<StatusHistoryEntry> applicationHistory(Long id) {
		UserAccount user = signedInUser.account();
		boolean isApplicant = user.getRole() == Role.APPLICANT;
		boolean visible = isApplicant
				? applications.existsByIdAndApplicantId(id, user.getId())
				: applications.existsById(id);
		if (!visible) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
		return changes.findByApplicationIdOrderByOccurredAtDescIdDesc(id).stream()
			.map(change -> StatusHistoryEntry.from(change, !isApplicant))
			.toList();
	}

	/** Only Staff and Managers can call this (see the controller), so the usernames are included. */
	public List<StatusHistoryEntry> animalHistory(Long id) {
		if (!animals.existsById(id)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
		return changes.findByAnimalIdOrderByOccurredAtDescIdDesc(id).stream()
			.map(change -> StatusHistoryEntry.from(change, true))
			.toList();
	}

}
