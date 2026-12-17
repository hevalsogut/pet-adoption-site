package com.petadoption.history;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/** Read access to the status history in the order required by its consumers. */
public interface StatusChangeRepository extends JpaRepository<StatusChange, Long> {

	List<StatusChange> findByAnimalIdOrderByIdAsc(Long animalId);

	List<StatusChange> findByApplicationIdOrderByIdAsc(Long applicationId);

	List<StatusChange> findByAnimalIdOrderByOccurredAtDescIdDesc(Long animalId);

	List<StatusChange> findByApplicationIdOrderByOccurredAtDescIdDesc(Long applicationId);

}
