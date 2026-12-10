package com.petadoption.animal;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

	List<Animal> findByStatus(AnimalStatus status);

	Optional<Animal> findByIdAndStatus(Long id, AnimalStatus status);

}
