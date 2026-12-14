package com.petadoption.history;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/** Read access to the status history, oldest entry first. Viewing it over the API is PET-48. */
public interface StatusChangeRepository extends JpaRepository<StatusChange, Long> {

	List<StatusChange> findByAnimalIdOrderByIdAsc(Long animalId);

	List<StatusChange> findByApplicationIdOrderByIdAsc(Long applicationId);

}
