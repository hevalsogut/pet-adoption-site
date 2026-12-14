package com.petadoption.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.animal.AnimalStatus;
import com.petadoption.animal.InvalidAnimalStatusTransitionException;
import com.petadoption.application.AdoptionApplication;
import com.petadoption.application.AdoptionApplicationRepository;
import com.petadoption.application.ApplicationStatus;
import com.petadoption.application.InvalidApplicationStatusTransitionException;
import com.petadoption.security.UserAccountRepository;

/**
 * PET-47 (FR-08): a status change and its history entry commit or roll back together. Not
 * {@code @Transactional}: each test commits real transactions, so it deletes its rows afterwards.
 */
@SpringBootTest
class StatusHistoryServiceTests {

	@Autowired
	private StatusHistoryService history;

	@Autowired
	private AnimalRepository animalRepository;

	@Autowired
	private AdoptionApplicationRepository applicationRepository;

	@Autowired
	private UserAccountRepository userAccountRepository;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long animalId;

	private Long applicationId;

	@BeforeEach
	void setUp() {
		transactionTemplate.executeWithoutResult(transaction -> {
			Animal luna = animalRepository.save(new Animal("Luna", "DOG", null, null, null));
			AdoptionApplication application = applicationRepository.save(new AdoptionApplication(luna,
					userAccountRepository.findByUsername("applicant").orElseThrow()));
			animalId = luna.getId();
			applicationId = application.getId();
		});
	}

	@AfterEach
	void deleteRows() {
		jdbcTemplate.update("DELETE FROM status_change WHERE animal_id = ? OR application_id = ?", animalId,
				applicationId);
		jdbcTemplate.update("DELETE FROM adoption_application WHERE id = ?", applicationId);
		jdbcTemplate.update("DELETE FROM pet WHERE id = ?", animalId);
	}

	@Test
	@WithMockUser(username = "staff")
	void applicationChangeWritesOneEntryWithActorTimeAndReason() {
		LocalDateTime before = LocalDateTime.now().minusSeconds(1);

		inTransaction(() -> history.changeApplicationStatus(application(), ApplicationStatus.IN_REVIEW,
				"Review started"));

		assertThat(applicationStatus()).isEqualTo("IN_REVIEW");
		List<Map<String, Object>> entries = applicationEntries();
		assertThat(entries).hasSize(1);
		Map<String, Object> entry = entries.get(0);
		assertThat(entry).containsEntry("previous_status", "SUBMITTED")
			.containsEntry("new_status", "IN_REVIEW")
			.containsEntry("reason", "Review started")
			.containsEntry("animal_id", null)
			.containsEntry("actor_id", userId("staff"));
		assertThat(((java.sql.Timestamp) entry.get("occurred_at")).toLocalDateTime()).isAfter(before);
	}

	@Test
	@WithMockUser(username = "staff")
	void forbiddenApplicationChangeWritesNoEntryAndChangesNothing() {
		assertThatThrownBy(() -> inTransaction(() -> history.changeApplicationStatus(application(),
				ApplicationStatus.FINALIZED, "Skipping review")))
			.isInstanceOf(InvalidApplicationStatusTransitionException.class);

		assertThat(applicationStatus()).isEqualTo("SUBMITTED");
		assertThat(applicationEntries()).isEmpty();
	}

	@Test
	@WithMockUser(username = "manager")
	void animalChangeWritesOneEntry() {
		inTransaction(() -> history.changeAnimalStatus(animal(), AnimalStatus.UNAVAILABLE, "Vet request"));

		assertThat(animalStatus()).isEqualTo("UNAVAILABLE");
		assertThat(animalEntries()).singleElement()
			.satisfies(entry -> assertThat(entry).containsEntry("previous_status", "AVAILABLE")
				.containsEntry("new_status", "UNAVAILABLE")
				.containsEntry("reason", "Vet request")
				.containsEntry("application_id", null)
				.containsEntry("actor_id", userId("manager")));
	}

	@Test
	@WithMockUser(username = "staff")
	void forbiddenAnimalChangeWritesNoEntryAndChangesNothing() {
		assertThatThrownBy(() -> inTransaction(
				() -> history.changeAnimalStatus(animal(), AnimalStatus.ADOPTED, "Skipping the hold")))
			.isInstanceOf(InvalidAnimalStatusTransitionException.class);

		assertThat(animalStatus()).isEqualTo("AVAILABLE");
		assertThat(animalEntries()).isEmpty();
	}

	@Test
	@WithMockUser(username = "staff")
	void whenTheCallerRollsBackNeitherTheChangeNorTheEntryIsKept() {
		assertThatThrownBy(() -> inTransaction(() -> {
			history.changeApplicationStatus(application(), ApplicationStatus.IN_REVIEW, "Review started");
			history.changeAnimalStatus(animal(), AnimalStatus.UNAVAILABLE, "Vet request");
			throw new IllegalStateException("A later step of the same operation failed");
		})).isInstanceOf(IllegalStateException.class);

		assertThat(applicationStatus()).isEqualTo("SUBMITTED");
		assertThat(animalStatus()).isEqualTo("AVAILABLE");
		assertThat(applicationEntries()).isEmpty();
		assertThat(animalEntries()).isEmpty();
	}

	@Test
	@WithMockUser(username = "staff")
	void severalChangesWriteOneEntryEachInOrder() {
		inTransaction(() -> history.changeApplicationStatus(application(), ApplicationStatus.IN_REVIEW, "Start"));
		inTransaction(() -> history.changeApplicationStatus(application(), ApplicationStatus.APPROVED, "Home ok"));

		assertThat(applicationEntries()).extracting(entry -> entry.get("new_status"))
			.containsExactly("IN_REVIEW", "APPROVED");
	}

	@Test
	@WithMockUser(username = "applicant")
	void submissionIsRecordedWithoutPreviousStatus() {
		inTransaction(() -> history.recordApplicationSubmitted(application()));

		assertThat(applicationEntries()).singleElement()
			.satisfies(entry -> assertThat(entry).containsEntry("previous_status", null)
				.containsEntry("new_status", "SUBMITTED")
				.containsEntry("actor_id", userId("applicant")));
	}

	@Test
	void withoutSignedInUserNothingChanges() {
		assertThatThrownBy(() -> inTransaction(() -> history.changeApplicationStatus(application(),
				ApplicationStatus.IN_REVIEW, "Review started")))
			.isInstanceOf(IllegalStateException.class);

		assertThat(applicationStatus()).isEqualTo("SUBMITTED");
		assertThat(applicationEntries()).isEmpty();
	}

	@Test
	@WithMockUser(username = "staff")
	void mustBeCalledInsideTheCallersTransaction() {
		assertThatThrownBy(() -> history.changeAnimalStatus(animalRepository.findById(animalId).orElseThrow(),
				AnimalStatus.UNAVAILABLE, "Vet request"))
			.isInstanceOf(IllegalTransactionStateException.class);

		assertThat(animalEntries()).isEmpty();
	}

	private void inTransaction(Runnable work) {
		transactionTemplate.executeWithoutResult(transaction -> work.run());
	}

	private AdoptionApplication application() {
		return applicationRepository.findById(applicationId).orElseThrow();
	}

	private Animal animal() {
		return animalRepository.findById(animalId).orElseThrow();
	}

	private String applicationStatus() {
		return jdbcTemplate.queryForObject("SELECT status FROM adoption_application WHERE id = ?", String.class,
				applicationId);
	}

	private String animalStatus() {
		return jdbcTemplate.queryForObject("SELECT status FROM pet WHERE id = ?", String.class, animalId);
	}

	private List<Map<String, Object>> applicationEntries() {
		return jdbcTemplate.queryForList("SELECT * FROM status_change WHERE application_id = ? ORDER BY id",
				applicationId);
	}

	private List<Map<String, Object>> animalEntries() {
		return jdbcTemplate.queryForList("SELECT * FROM status_change WHERE animal_id = ? ORDER BY id", animalId);
	}

	private Long userId(String username) {
		return userAccountRepository.findByUsername(username).orElseThrow().getId();
	}

}
