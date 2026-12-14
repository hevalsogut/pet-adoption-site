package com.petadoption.history;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Database rules of the status_change table from V6. Each test rolls back. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class StatusChangeTableTests {

	private static final String INSERT = "INSERT INTO status_change "
			+ "(animal_id, application_id, previous_status, new_status, actor_id) VALUES (?, ?, ?, ?, ?)";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long animalId;

	private Long applicationId;

	private Long actorId;

	@BeforeEach
	void setUp() {
		actorId = jdbcTemplate.queryForObject("SELECT id FROM app_user WHERE username = 'staff'", Long.class);
		Long applicantId = jdbcTemplate.queryForObject("SELECT id FROM app_user WHERE username = 'applicant'",
				Long.class);
		jdbcTemplate.update("INSERT INTO pet (name, species) VALUES ('Luna', 'DOG')");
		animalId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM pet", Long.class);
		jdbcTemplate.update("INSERT INTO adoption_application (animal_id, applicant_id) VALUES (?, ?)", animalId,
				applicantId);
		applicationId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM adoption_application", Long.class);
	}

	@Test
	void entryForAnAnimalOrAnApplicationIsAccepted() {
		assertThatCode(() -> {
			jdbcTemplate.update(INSERT, animalId, null, "AVAILABLE", "UNAVAILABLE", actorId);
			jdbcTemplate.update(INSERT, null, applicationId, "SUBMITTED", "IN_REVIEW", actorId);
		}).doesNotThrowAnyException();
	}

	@Test
	void entryMustNotReferToBothAnAnimalAndAnApplication() {
		assertThatThrownBy(() -> jdbcTemplate.update(INSERT, animalId, applicationId, "A", "B", actorId))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void entryMustReferToAnAnimalOrAnApplication() {
		assertThatThrownBy(() -> jdbcTemplate.update(INSERT, null, null, "A", "B", actorId))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void entryNeedsAKnownActor() {
		assertThatThrownBy(() -> jdbcTemplate.update(INSERT, animalId, null, "AVAILABLE", "UNAVAILABLE", -1L))
			.isInstanceOf(DataIntegrityViolationException.class);
		assertThatThrownBy(() -> jdbcTemplate.update(INSERT, animalId, null, "AVAILABLE", "UNAVAILABLE", null))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void entryNeedsANewStatus() {
		assertThatThrownBy(() -> jdbcTemplate.update(INSERT, animalId, null, "AVAILABLE", null, actorId))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

}
