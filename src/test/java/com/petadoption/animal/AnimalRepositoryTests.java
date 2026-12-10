package com.petadoption.animal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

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
			Animal animal = new Animal("Pamuk " + status, "RABBIT", null, null, null);
			animal.setStatus(status);
			Long id = animalRepository.saveAndFlush(animal).getId();

			String stored = jdbcTemplate.queryForObject(
					"SELECT status FROM pet WHERE id = ?", String.class, id);

			assertThat(stored).isEqualTo(status.name());
		}
	}

	@Test
	void findsAnimalsByStatus() {
		Animal available = animalRepository.save(new Animal("Karabaş", "DOG", null, null, null));
		Animal adopted = new Animal("Tekir", "CAT", null, null, null);
		adopted.setStatus(AnimalStatus.ADOPTED);
		animalRepository.save(adopted);
		entityManager.flush();

		assertThat(animalRepository.findByStatus(AnimalStatus.AVAILABLE))
				.extracting(Animal::getId)
				.contains(available.getId())
				.doesNotContain(adopted.getId());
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
