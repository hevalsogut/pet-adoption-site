package com.petadoption.animal;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

	List<Animal> findByStatus(AnimalStatus status);

	Optional<Animal> findByIdAndStatus(Long id, AnimalStatus status);

	/**
	 * Loads an animal to change it. The row stays locked until the transaction ends, so two changes
	 * at the same time run one after the other and neither overwrites the other.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Animal a where a.id = :id")
	Optional<Animal> findByIdForUpdate(@Param("id") Long id);

}
