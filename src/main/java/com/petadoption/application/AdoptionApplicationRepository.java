package com.petadoption.application;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface AdoptionApplicationRepository extends JpaRepository<AdoptionApplication, Long> {

	/** For example the open applications of an animal, to close them when it is placed (PET-44). */
	List<AdoptionApplication> findByAnimalIdAndStatusIn(Long animalId, Collection<ApplicationStatus> statuses);

	/** An applicant's own applications (PET-38). */
	List<AdoptionApplication> findByApplicantId(Long applicantId);

	/** An applicant's own applications, newest first; the id breaks ties between equal times (PET-38). */
	List<AdoptionApplication> findByApplicantIdOrderBySubmittedAtDescIdDesc(Long applicantId);

	boolean existsByIdAndApplicantId(Long id, Long applicantId);

	/** Whether the applicant already has an open application for the animal (PET-36). */
	boolean existsByAnimalIdAndApplicantIdAndStatusIn(Long animalId, Long applicantId,
			Collection<ApplicationStatus> statuses);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from AdoptionApplication a where a.id = :id")
	Optional<AdoptionApplication> findByIdForUpdate(@Param("id") Long id);

}
