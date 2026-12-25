package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccount;
import com.petadoption.security.UserAccountRepository;

/**
 * When a Manager finalizes an application, every other open application for the same animal is Closed
 * with the reason "animal placed", in the same transaction and with a history entry each (FR-06, PET-44,
 * SRS FS-02 and SC-03). The requests commit for real, so the fixture is removed after each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApplicationClosureOnFinalizationTests {

	private static final String FINALIZE = "/api/applications/{id}/finalize";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private AdoptionApplicationRepository applications;

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private TransactionTemplate transactions;

	@Autowired
	private JdbcTemplate jdbc;

	private Animal luna;

	private Animal milo;

	private UserAccount applicantA;

	private UserAccount applicantB;

	private UserAccount applicantC;

	private UserAccount applicantD;

	@BeforeEach
	void createAnimalsAndApplicants() {
		for (String username : List.of("closure-b", "closure-c", "closure-d")) {
			jdbc.update("""
					INSERT INTO app_user (username, password_hash, role)
					SELECT ?, password_hash, role FROM app_user WHERE username = 'applicant'
					""", username);
		}
		applicantA = users.findByUsername("applicant").orElseThrow();
		applicantB = users.findByUsername("closure-b").orElseThrow();
		applicantC = users.findByUsername("closure-c").orElseThrow();
		applicantD = users.findByUsername("closure-d").orElseThrow();
		luna = animals.save(new Animal("Luna", "DOG", null, null, null));
		milo = animals.save(new Animal("Milo", "CAT", null, null, null));
		jdbc.update("UPDATE pet SET status = 'ON_HOLD' WHERE id = ?", luna.getId());
	}

	@AfterEach
	void deleteFixture() {
		for (Animal animal : List.of(luna, milo)) {
			jdbc.update("""
					DELETE FROM finalization_rejection
					WHERE application_id IN (SELECT id FROM adoption_application WHERE animal_id = ?)
					""", animal.getId());
			jdbc.update("DELETE FROM status_change WHERE animal_id = ? OR application_id IN "
					+ "(SELECT id FROM adoption_application WHERE animal_id = ?)", animal.getId(), animal.getId());
			jdbc.update("DELETE FROM adoption_application WHERE animal_id = ?", animal.getId());
			jdbc.update("DELETE FROM pet WHERE id = ?", animal.getId());
		}
		jdbc.update("DELETE FROM app_user WHERE username IN ('closure-b', 'closure-c', 'closure-d')");
	}

	@Test
	void finalizingClosesEveryOtherOpenApplicationWithAnimalPlaced() throws Exception {
		Long a = application(luna, applicantA, ApplicationStatus.APPROVED);
		Long b = application(luna, applicantB, ApplicationStatus.SUBMITTED);
		Long c = application(luna, applicantC, ApplicationStatus.IN_REVIEW);
		Long d = application(luna, applicantD, ApplicationStatus.APPROVED);

		finalizeAsManager(a).andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("FINALIZED"))
			.andExpect(jsonPath("$.animalStatus").value("ADOPTED"));

		assertThat(statusAndReason(a)).containsExactly("FINALIZED", "Adoption completed");
		assertThat(statusAndReason(b)).containsExactly("CLOSED", "animal placed");
		assertThat(statusAndReason(c)).containsExactly("CLOSED", "animal placed");
		assertThat(statusAndReason(d)).containsExactly("CLOSED", "animal placed");
		assertThat(jdbc.queryForObject("SELECT status FROM pet WHERE id = ?", String.class, luna.getId()))
			.isEqualTo("ADOPTED");
	}

	@Test
	void eachClosureHasAHistoryEntryWithTheManagerAsActor() throws Exception {
		Long a = application(luna, applicantA, ApplicationStatus.APPROVED);
		Long b = application(luna, applicantB, ApplicationStatus.SUBMITTED);
		Long c = application(luna, applicantC, ApplicationStatus.IN_REVIEW);
		Long d = application(luna, applicantD, ApplicationStatus.APPROVED);

		finalizeAsManager(a).andExpect(status().isOk());

		assertThat(history(a)).singleElement().satisfies(entry -> assertThat(entry)
			.containsEntry("previous_status", "APPROVED").containsEntry("new_status", "FINALIZED")
			.containsEntry("reason", "Adoption completed").containsEntry("actor", "manager"));
		Map<Long, String> previous = Map.of(b, "SUBMITTED", c, "IN_REVIEW", d, "APPROVED");
		previous.forEach((id, previousStatus) -> assertThat(history(id)).singleElement().satisfies(entry -> {
			assertThat(entry).containsEntry("previous_status", previousStatus)
				.containsEntry("new_status", "CLOSED")
				.containsEntry("reason", "animal placed")
				.containsEntry("actor", "manager");
			assertThat(entry.get("occurred_at")).isNotNull();
		}));
		assertThat(animalHistory(luna)).singleElement().satisfies(entry -> assertThat(entry)
			.containsEntry("previous_status", "ON_HOLD").containsEntry("new_status", "ADOPTED")
			.containsEntry("actor", "manager"));
	}

	@Test
	void endedApplicationsKeepTheirStatusAndGetNoHistory() throws Exception {
		Long a = application(luna, applicantA, ApplicationStatus.APPROVED);
		Long rejected = application(luna, applicantB, ApplicationStatus.REJECTED);
		Long withdrawn = application(luna, applicantC, ApplicationStatus.WITHDRAWN);

		finalizeAsManager(a).andExpect(status().isOk());

		assertThat(statusAndReason(rejected)).containsExactly("REJECTED", "No garden for a large dog");
		assertThat(statusAndReason(withdrawn)).containsExactly("WITHDRAWN", "Changed my mind");
		assertThat(history(rejected)).isEmpty();
		assertThat(history(withdrawn)).isEmpty();
	}

	@Test
	void applicationsForOtherAnimalsAreNotTouched() throws Exception {
		Long a = application(luna, applicantA, ApplicationStatus.APPROVED);
		Long forMilo = application(milo, applicantB, ApplicationStatus.SUBMITTED);

		finalizeAsManager(a).andExpect(status().isOk());

		assertThat(statusAndReason(forMilo).get(0)).isEqualTo("SUBMITTED");
		assertThat(history(forMilo)).isEmpty();
	}

	@Test
	void theAffectedApplicantSeesTheClosedStatusAndReason() throws Exception {
		Long a = application(luna, applicantA, ApplicationStatus.APPROVED);
		Long b = application(luna, applicantB, ApplicationStatus.IN_REVIEW);

		finalizeAsManager(a).andExpect(status().isOk());

		mockMvc.perform(get("/api/applications/mine").with(httpBasic("closure-b", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(b))
			.andExpect(jsonPath("$[0].status").value("CLOSED"))
			.andExpect(jsonPath("$[0].statusReason").value("animal placed"));
		mockMvc.perform(get("/api/applications/{id}", b).with(httpBasic("closure-b", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("CLOSED"))
			.andExpect(jsonPath("$.statusReason").value("animal placed"));
	}

	@Test
	void aFailedFinalizationClosesNothing() throws Exception {
		Long a = application(luna, applicantA, ApplicationStatus.APPROVED);
		Long b = application(luna, applicantB, ApplicationStatus.SUBMITTED);
		jdbc.update("UPDATE pet SET status = 'AVAILABLE' WHERE id = ?", luna.getId());

		finalizeAsManager(a).andExpect(status().isConflict());

		assertThat(statusAndReason(a).get(0)).isEqualTo("APPROVED");
		assertThat(statusAndReason(b).get(0)).isEqualTo("SUBMITTED");
		assertThat(history(a)).isEmpty();
		assertThat(history(b)).isEmpty();
		assertThat(animalHistory(luna)).isEmpty();
	}

	@Test
	void finalizingAnApplicationThatIsNotApprovedClosesNothing() throws Exception {
		Long a = application(luna, applicantA, ApplicationStatus.IN_REVIEW);
		Long b = application(luna, applicantB, ApplicationStatus.SUBMITTED);

		finalizeAsManager(a).andExpect(status().isConflict());

		assertThat(statusAndReason(a).get(0)).isEqualTo("IN_REVIEW");
		assertThat(statusAndReason(b).get(0)).isEqualTo("SUBMITTED");
		assertThat(history(b)).isEmpty();
	}

	@Test
	void unknownApplicationStillGetsNotFound() throws Exception {
		finalizeAsManager(Long.MAX_VALUE).andExpect(status().isNotFound());
	}

	@Test
	void secondFinalizationPreservesApprovedApplicationAndRecordsOnlyTheRejectedAttempt() throws Exception {
		Long winner = application(luna, applicantA, ApplicationStatus.FINALIZED);
		Long attempted = application(luna, applicantB, ApplicationStatus.APPROVED);
		jdbc.update("UPDATE pet SET status = 'ADOPTED' WHERE id = ?", luna.getId());

		finalizeAsManager(attempted)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("This animal already has a finalized application."));

		assertThat(statusAndReason(winner)).containsExactly("FINALIZED", "Adoption completed");
		assertThat(statusAndReason(attempted)).containsExactly("APPROVED", "Home check passed");
		assertThat(jdbc.queryForObject("SELECT status FROM pet WHERE id = ?", String.class, luna.getId()))
			.isEqualTo("ADOPTED");
		assertThat(history(winner)).isEmpty();
		assertThat(history(attempted)).isEmpty();
		assertThat(animalHistory(luna)).isEmpty();
		assertRejectedAttempt(attempted);
	}

	@Test
	void attemptingToFinalizeAClosedCompetitorAlsoRecordsTheRejection() throws Exception {
		Long winner = application(luna, applicantA, ApplicationStatus.APPROVED);
		Long attempted = application(luna, applicantB, ApplicationStatus.APPROVED);
		finalizeAsManager(winner).andExpect(status().isOk());

		finalizeAsManager(attempted)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("This animal already has a finalized application."));

		assertThat(statusAndReason(attempted)).containsExactly("CLOSED", "animal placed");
		assertThat(history(attempted)).hasSize(1);
		assertRejectedAttempt(attempted);
	}

	@Test
	void databaseRejectsTwoFinalizedApplicationsForTheSameAnimal() {
		application(luna, applicantA, ApplicationStatus.FINALIZED);

		assertThatThrownBy(() -> application(luna, applicantB, ApplicationStatus.FINALIZED))
			.isInstanceOf(DataIntegrityViolationException.class);

		application(milo, applicantB, ApplicationStatus.FINALIZED);
		assertThat(jdbc.queryForObject("""
				SELECT COUNT(*) FROM adoption_application WHERE animal_id = ? AND status = 'FINALIZED'
				""", Long.class, luna.getId())).isEqualTo(1L);
	}

	@Test
	void concurrentFinalizationsAllowOneWinnerAndRejectTheOtherWithoutStateChanges() throws Exception {
		Long a = application(luna, applicantA, ApplicationStatus.APPROVED);
		Long b = application(luna, applicantB, ApplicationStatus.APPROVED);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);

		try (ExecutorService workers = Executors.newFixedThreadPool(2)) {
			Future<MvcResult> first = workers.submit(() -> finalizeAtSignal(a, ready, start));
			Future<MvcResult> second = workers.submit(() -> finalizeAtSignal(b, ready, start));
			boolean bothReady = ready.await(10, TimeUnit.SECONDS);
			start.countDown();
			assertThat(bothReady).isTrue();

			MockHttpServletResponse responseA = first.get(20, TimeUnit.SECONDS).getResponse();
			MockHttpServletResponse responseB = second.get(20, TimeUnit.SECONDS).getResponse();
			assertThat(List.of(responseA.getStatus(), responseB.getStatus())).containsExactlyInAnyOrder(200, 409);

			boolean aWon = responseA.getStatus() == 200;
			Long winner = aWon ? a : b;
			Long loser = aWon ? b : a;
			assertThat((aWon ? responseA : responseB).getContentAsString())
				.contains("\"status\":\"FINALIZED\"", "\"animalStatus\":\"ADOPTED\"");
			assertThat((aWon ? responseB : responseA).getContentAsString())
				.contains("This animal already has a finalized application.");

			assertThat(statusAndReason(winner)).containsExactly("FINALIZED", "Adoption completed");
			assertThat(statusAndReason(loser)).containsExactly("CLOSED", "animal placed");
			assertThat(jdbc.queryForObject("SELECT status FROM pet WHERE id = ?", String.class, luna.getId()))
				.isEqualTo("ADOPTED");
			assertThat(history(winner)).singleElement().satisfies(entry -> assertThat(entry)
				.containsEntry("previous_status", "APPROVED").containsEntry("new_status", "FINALIZED"));
			assertThat(history(loser)).singleElement().satisfies(entry -> assertThat(entry)
				.containsEntry("previous_status", "APPROVED").containsEntry("new_status", "CLOSED")
				.containsEntry("reason", "animal placed"));
			assertThat(animalHistory(luna)).singleElement().satisfies(entry -> assertThat(entry)
				.containsEntry("previous_status", "ON_HOLD").containsEntry("new_status", "ADOPTED"));
			assertRejectedAttempt(loser);
			assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM finalization_rejection WHERE application_id = ?",
					Long.class, winner)).isZero();
		}
	}

	private MvcResult finalizeAtSignal(Long applicationId, CountDownLatch ready, CountDownLatch start)
			throws Exception {
		ready.countDown();
		if (!start.await(10, TimeUnit.SECONDS)) {
			throw new IllegalStateException("Concurrent finalization start signal timed out");
		}
		return finalizeAsManager(applicationId).andReturn();
	}

	private void assertRejectedAttempt(Long attempted) {
		assertThat(jdbc.queryForList("""
				SELECT u.username AS actor, a.reason, a.occurred_at
				FROM finalization_rejection a JOIN app_user u ON a.actor_id = u.id
				WHERE a.application_id = ?
				""", attempted)).singleElement().satisfies(entry -> {
					assertThat(entry).containsEntry("actor", "manager")
						.containsEntry("reason", "This animal already has a finalized application.");
					assertThat(entry.get("occurred_at")).isNotNull();
				});
	}

	private ResultActions finalizeAsManager(Long id) throws Exception {
		return mockMvc.perform(post(FINALIZE, id).with(httpBasic("manager", "manager")));
	}

	private Long application(Animal animal, UserAccount owner, ApplicationStatus status) {
		return transactions.execute(transaction -> applications
			.save(TestApplications.inStatus(animals.findById(animal.getId()).orElseThrow(), owner, status))
			.getId());
	}

	private List<String> statusAndReason(Long id) {
		Map<String, Object> row = jdbc.queryForMap(
				"SELECT status, status_reason FROM adoption_application WHERE id = ?", id);
		return java.util.Arrays.asList((String) row.get("status"), (String) row.get("status_reason"));
	}

	private List<Map<String, Object>> history(Long applicationId) {
		return jdbc.queryForList("""
				SELECT s.previous_status, s.new_status, s.reason, s.occurred_at, u.username AS actor
				FROM status_change s JOIN app_user u ON u.id = s.actor_id
				WHERE s.application_id = ?
				""", applicationId);
	}

	private List<Map<String, Object>> animalHistory(Animal animal) {
		return jdbc.queryForList("""
				SELECT s.previous_status, s.new_status, u.username AS actor
				FROM status_change s JOIN app_user u ON u.id = s.actor_id
				WHERE s.animal_id = ?
				""", animal.getId());
	}

}
