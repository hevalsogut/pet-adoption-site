package com.petadoption.animal;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

	List<Animal> findByStatus(AnimalStatus status);

}
