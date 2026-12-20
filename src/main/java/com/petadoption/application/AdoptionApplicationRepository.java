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

	/**
	 * The animal of an application, read without loading or locking the application. Approval and
	 * finalization use it to lock the animal before the application (PET-44, architecture decision D1).
	 * A scalar query on purpose: a loaded entity would stay in the persistence context, and a later
	 * locking query would return that copy without refreshing its status.
	 */
	@Query("select a.animal.id from AdoptionApplication a where a.id = :id")
	Optional<Long> findAnimalIdById(@Param("id") Long id);

	/** Every application for the animal, locked in id order, so concurrent callers lock them in the same order (PET-44). */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from AdoptionApplication a where a.animal.id = :animalId order by a.id")
	List<AdoptionApplication> findByAnimalIdForUpdate(@Param("animalId") Long animalId);

}
