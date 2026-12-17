package com.petadoption.application;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AdoptionApplicationRepository extends JpaRepository<AdoptionApplication, Long> {

	/** For example the open applications of an animal, to close them when it is placed (PET-44). */
	List<AdoptionApplication> findByAnimalIdAndStatusIn(Long animalId, Collection<ApplicationStatus> statuses);

	/** An applicant's own applications (PET-38). */
	List<AdoptionApplication> findByApplicantId(Long applicantId);

	boolean existsByIdAndApplicantId(Long id, Long applicantId);

	/** Whether the applicant already has an open application for the animal (PET-36). */
	boolean existsByAnimalIdAndApplicantIdAndStatusIn(Long animalId, Long applicantId,
			Collection<ApplicationStatus> statuses);

}
