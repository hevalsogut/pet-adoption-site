package com.petadoption.animal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Uses the H2 database from application-test.properties, so Flyway builds the schema
// and Hibernate validates the entity against it.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AnimalRepositoryTests {

	@Autowired
	private AnimalRepository animalRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void savesAndReloadsEveryField() {
		Animal saved = animalRepository.save(
				new Animal("Luna", "DOG", "Kangal", 3, "Calm, good with children."));
		entityManager.flush();
		entityManager.clear();

		Animal found = animalRepository.findById(saved.getId()).orElseThrow();

		assertThat(found.getName()).isEqualTo("Luna");
		assertThat(found.getSpecies()).isEqualTo("DOG");
		assertThat(found.getBreed()).isEqualTo("Kangal");
		assertThat(found.getAge()).isEqualTo(3);
		assertThat(found.getDescription()).isEqualTo("Calm, good with children.");
		assertThat(found.getCreatedAt()).isNotNull();
	}

	@Test
	void newAnimalIsAvailable() {
		Animal saved = animalRepository.saveAndFlush(new Animal("Boncuk", "CAT", null, null, null));

		assertThat(saved.getStatus()).isEqualTo(AnimalStatus.AVAILABLE);
	}

	@Test
	void storesEveryStatusByName() {
		for (AnimalStatus status : AnimalStatus.values()) {
			Animal animal = TestAnimals.inStatus("Pamuk " + status, status);
			Long id = animalRepository.saveAndFlush(animal).getId();

			String stored = jdbcTemplate.queryForObject(
					"SELECT status FROM pet WHERE id = ?", String.class, id);

			assertThat(stored).isEqualTo(status.name());
		}
	}

	@Test
	void findsAnimalsByStatus() {
		Animal available = animalRepository.save(new Animal("Karabaş", "DOG", null, null, null));
		Animal adopted = animalRepository.save(TestAnimals.inStatus("Tekir", AnimalStatus.ADOPTED));
		entityManager.flush();

		assertThat(animalRepository.findByStatus(AnimalStatus.AVAILABLE))
				.extracting(Animal::getId)
				.contains(available.getId())
				.doesNotContain(adopted.getId());
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void staleAnimalEditCannotOverwriteACommittedStatusChange() {
		Animal animal = animalRepository.saveAndFlush(new Animal("Luna", "DOG", null, null, null));
		Long id = animal.getId();
		try {
			Animal stale = animalRepository.findById(id).orElseThrow();
			Animal current = animalRepository.findById(id).orElseThrow();
			current.changeStatus(AnimalStatus.ON_HOLD, "Application approved");
			animalRepository.saveAndFlush(current);

			stale.setName("Stale edit");
			assertThatThrownBy(() -> animalRepository.saveAndFlush(stale))
				.isInstanceOf(OptimisticLockingFailureException.class);

			Animal reloaded = animalRepository.findById(id).orElseThrow();
			assertThat(reloaded.getName()).isEqualTo("Luna");
			assertThat(reloaded.getStatus()).isEqualTo(AnimalStatus.ON_HOLD);
			assertThat(reloaded.getStatusReason()).isEqualTo("Application approved");
		}
		finally {
			animalRepository.deleteById(id);
		}
	}

	@Test
	void databaseRejectsUnknownStatus() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO pet (name, species, status) VALUES ('Duman', 'CAT', 'LOST')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void databaseRejectsNegativeAge() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO pet (name, species, age) VALUES ('Duman', 'CAT', -1)"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

}
