package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccount;
import com.petadoption.security.UserAccountRepository;

// Uses the H2 database from application-test.properties, so Flyway builds the schema
// (including V5) and Hibernate validates the entity against it.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AdoptionApplicationRepositoryTests {

	@Autowired
	private AdoptionApplicationRepository applicationRepository;

	@Autowired
	private AnimalRepository animalRepository;

	@Autowired
	private UserAccountRepository userAccountRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Animal luna;

	private UserAccount applicant;

	@BeforeEach
	void setUp() {
		luna = animalRepository.saveAndFlush(new Animal("Luna", "DOG", "Kangal", 3, null));
		// Seeded by V2__create_app_user_table.sql.
		applicant = userAccountRepository.findByUsername("applicant").orElseThrow();
	}

	@Test
	void savesAndReloadsTheAnimalApplicantAndStatus() {
		Long id = applicationRepository.saveAndFlush(new AdoptionApplication(luna, applicant)).getId();
		entityManager.clear();

		AdoptionApplication found = applicationRepository.findById(id).orElseThrow();

		assertThat(found.getAnimal().getId()).isEqualTo(luna.getId());
		assertThat(found.getApplicant().getUsername()).isEqualTo("applicant");
		assertThat(found.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
		assertThat(found.getStatusReason()).isNull();
		assertThat(found.getSubmittedAt()).isNotNull();
	}

	@Test
	void storesEveryStatusByName() {
		for (ApplicationStatus status : ApplicationStatus.values()) {
			Long id = applicationRepository
				.saveAndFlush(TestApplications.inStatus(luna, applicant, status)).getId();

			String stored = jdbcTemplate.queryForObject(
					"SELECT status FROM adoption_application WHERE id = ?", String.class, id);

			assertThat(stored).isEqualTo(status.name());
		}
	}

	@Test
	void findsApplicationsByAnimalAndStatus() {
		AdoptionApplication open = applicationRepository.save(
				TestApplications.inStatus(luna, applicant, ApplicationStatus.IN_REVIEW));
		AdoptionApplication rejected = applicationRepository.save(
				TestApplications.inStatus(luna, applicant, ApplicationStatus.REJECTED));
		Animal other = animalRepository.save(new Animal("Boncuk", "CAT", null, null, null));
		AdoptionApplication otherAnimal = applicationRepository.save(new AdoptionApplication(other, applicant));
		entityManager.flush();

		assertThat(applicationRepository.findByAnimalIdAndStatusIn(luna.getId(), ApplicationStatus.openStatuses()))
			.extracting(AdoptionApplication::getId)
			.contains(open.getId())
			.doesNotContain(rejected.getId(), otherAnimal.getId());
	}

	@Test
	void findsApplicationsByApplicant() {
		AdoptionApplication mine = applicationRepository.saveAndFlush(new AdoptionApplication(luna, applicant));

		assertThat(applicationRepository.findByApplicantId(applicant.getId()))
			.extracting(AdoptionApplication::getId)
			.contains(mine.getId());
	}

	@Test
	void databaseRejectsUnknownAnimal() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO adoption_application (animal_id, applicant_id) VALUES (?, ?)",
				-1L, applicant.getId()))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void databaseRejectsUnknownApplicant() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO adoption_application (animal_id, applicant_id) VALUES (?, ?)",
				luna.getId(), -1L))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void databaseRejectsUnknownStatus() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO adoption_application (animal_id, applicant_id, status) VALUES (?, ?, 'PENDING')",
				luna.getId(), applicant.getId()))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void databaseDefaultsToSubmitted() {
		jdbcTemplate.update("INSERT INTO adoption_application (animal_id, applicant_id) VALUES (?, ?)",
				luna.getId(), applicant.getId());

		String status = jdbcTemplate.queryForObject(
				"SELECT status FROM adoption_application WHERE animal_id = ?", String.class, luna.getId());

		assertThat(status).isEqualTo("SUBMITTED");
	}

}
