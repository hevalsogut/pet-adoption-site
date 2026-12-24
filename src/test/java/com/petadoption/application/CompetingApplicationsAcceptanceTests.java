package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * PET-50 acceptance scenario SC-03 from docs/SRS.md: competing applications for Luna, through the API.
 * Two applicants apply for Luna, both applications are reviewed and approved, and one is finalized: the
 * other is Closed with "animal placed". The second test replaces the finalization with two Managers
 * finalizing at the same time (SC-03 concurrent activity, SRS review finding R-02). Every request commits
 * for real, so the fixture is removed after each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CompetingApplicationsAcceptanceTests {

	private static final String APPLICANT_A = "applicant";

	private static final String APPLICANT_B = "luna-applicant-b";

	private static final String SECOND_MANAGER = "luna-manager-2";

	private static final String APPROVAL_A = "Home visit passed, experienced dog owner";

	private static final String APPROVAL_B = "Home visit passed, fenced garden";

	private static final String ALREADY_PLACED = "This animal already has a finalized application.";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper json;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private JdbcTemplate jdbc;

	private Long luna;

	@BeforeEach
	void createLunaAndAccounts() {
		// Seed data has one Applicant and one Manager; B and a second Manager reuse their password hashes.
		jdbc.update("""
				INSERT INTO app_user (username, password_hash, role)
				SELECT ?, password_hash, role FROM app_user WHERE username = 'applicant'
				""", APPLICANT_B);
		jdbc.update("""
				INSERT INTO app_user (username, password_hash, role)
				SELECT ?, password_hash, role FROM app_user WHERE username = 'manager'
				""", SECOND_MANAGER);
		luna = animals.save(new Animal("Luna", "DOG", null, null, null)).getId();
	}

	@AfterEach
	void deleteFixture() {
		jdbc.update("""
				DELETE FROM finalization_rejection
				WHERE application_id IN (SELECT id FROM adoption_application WHERE animal_id = ?)
				""", luna);
		jdbc.update("""
				DELETE FROM status_change WHERE animal_id = ? OR application_id IN
				(SELECT id FROM adoption_application WHERE animal_id = ?)
				""", luna, luna);
		jdbc.update("DELETE FROM adoption_application WHERE animal_id = ?", luna);
		jdbc.update("DELETE FROM pet WHERE id = ?", luna);
		jdbc.update("DELETE FROM app_user WHERE username IN (?, ?)", APPLICANT_B, SECOND_MANAGER);
	}

	@Test
	void sc03ManagerFinalizesAAndBIsClosedWithAnimalPlaced() throws Exception {
		long a = submit(APPLICANT_A);
		long b = submit(APPLICANT_B);
		approveAfterReview(a, APPROVAL_A);
		approveAfterReview(b, APPROVAL_B);

		mockMvc.perform(get("/api/animals/{id}", luna).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ON_HOLD"));

		mockMvc.perform(post("/api/applications/{id}/finalize", a).with(httpBasic("manager", "manager")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(a))
			.andExpect(jsonPath("$.status").value("FINALIZED"))
			.andExpect(jsonPath("$.animalId").value(luna))
			.andExpect(jsonPath("$.animalStatus").value("ADOPTED"));

		// Final state: Luna Adopted, exactly one Finalized application, B Closed with "animal placed".
		assertFinalState(a, b);
		mockMvc.perform(get("/api/applications/{id}", b).with(httpBasic(APPLICANT_B, "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("CLOSED"))
			.andExpect(jsonPath("$.statusReason").value(ApplicationFinalizationService.CLOSED_REASON));

		// Complete history, newest first, with actor and reason for every committed change.
		expectApplicationHistory(a, "FINALIZED", "manager", ApplicationFinalizationService.FINALIZED_REASON,
				APPLICANT_A, APPROVAL_A);
		expectApplicationHistory(b, "CLOSED", "manager", ApplicationFinalizationService.CLOSED_REASON,
				APPLICANT_B, APPROVAL_B);
		// One hold entry only: the second approval keeps the existing hold.
		mockMvc.perform(get("/api/animals/{id}/history", luna).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].previousStatus").value("ON_HOLD"))
			.andExpect(jsonPath("$[0].newStatus").value("ADOPTED"))
			.andExpect(jsonPath("$[0].actorUsername").value("manager"))
			.andExpect(jsonPath("$[0].reason").value(ApplicationFinalizationService.FINALIZED_REASON))
			.andExpect(jsonPath("$[1].previousStatus").value("AVAILABLE"))
			.andExpect(jsonPath("$[1].newStatus").value("ON_HOLD"))
			.andExpect(jsonPath("$[1].actorUsername").value("staff"))
			.andExpect(jsonPath("$[1].reason").value(APPROVAL_A));
		assertThat(rejectionsFor(a)).isEmpty();
		assertThat(rejectionsFor(b)).isEmpty();

		// SC-03 exception: finalizing B afterwards returns 409, changes nothing and is audited separately.
		Snapshot afterPlacement = snapshot();
		mockMvc.perform(post("/api/applications/{id}/finalize", b).with(httpBasic("manager", "manager")))
			.andExpect(status().isConflict());
		assertThat(snapshot()).isEqualTo(afterPlacement);
		assertThat(rejectionsFor(b)).singleElement()
			.satisfies(row -> assertThat(row).containsEntry("actor", "manager").containsEntry("reason", ALREADY_PLACED));
	}

	@Test
	void sc03TwoManagersFinalizeAtTheSameTimeAndExactlyOneSucceeds() throws Exception {
		long a = submit(APPLICANT_A);
		long b = submit(APPLICANT_B);
		approveAfterReview(a, APPROVAL_A);
		approveAfterReview(b, APPROVAL_B);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);

		MockHttpServletResponse responseA;
		MockHttpServletResponse responseB;
		try (ExecutorService managers = Executors.newFixedThreadPool(2)) {
			Future<MockHttpServletResponse> first = managers.submit(() -> finalizeAtSignal(a, "manager", ready, start));
			Future<MockHttpServletResponse> second = managers
				.submit(() -> finalizeAtSignal(b, SECOND_MANAGER, ready, start));
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			responseA = first.get(20, TimeUnit.SECONDS);
			responseB = second.get(20, TimeUnit.SECONDS);
		}

		assertThat(List.of(responseA.getStatus(), responseB.getStatus())).containsExactlyInAnyOrder(200, 409);
		boolean aWon = responseA.getStatus() == 200;
		long winner = aWon ? a : b;
		long loser = aWon ? b : a;
		String winningManager = aWon ? "manager" : SECOND_MANAGER;
		String losingManager = aWon ? SECOND_MANAGER : "manager";
		assertThat((aWon ? responseA : responseB).getContentAsString())
			.contains("\"status\":\"FINALIZED\"", "\"animalStatus\":\"ADOPTED\"");
		assertThat((aWon ? responseB : responseA).getContentAsString()).contains(ALREADY_PLACED);

		assertFinalState(winner, loser);
		// The loser ends Closed only because the winner's transaction closed it (R-02): its own request
		// wrote no status change, only the separate audit event.
		expectApplicationHistory(winner, "FINALIZED", winningManager, ApplicationFinalizationService.FINALIZED_REASON,
				aWon ? APPLICANT_A : APPLICANT_B, aWon ? APPROVAL_A : APPROVAL_B);
		expectApplicationHistory(loser, "CLOSED", winningManager, ApplicationFinalizationService.CLOSED_REASON,
				aWon ? APPLICANT_B : APPLICANT_A, aWon ? APPROVAL_B : APPROVAL_A);
		assertThat(jdbc.queryForObject("""
				SELECT COUNT(*) FROM status_change s JOIN app_user u ON s.actor_id = u.id
				WHERE u.username = ?
				""", Long.class, losingManager)).isZero();
		assertThat(rejectionsFor(winner)).isEmpty();
		assertThat(rejectionsFor(loser)).singleElement()
			.satisfies(row -> assertThat(row).containsEntry("actor", losingManager).containsEntry("reason", ALREADY_PLACED));
		mockMvc.perform(get("/api/animals/{id}/history", luna).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].newStatus").value("ADOPTED"))
			.andExpect(jsonPath("$[0].actorUsername").value(winningManager))
			.andExpect(jsonPath("$[1].newStatus").value("ON_HOLD"));
	}

	private long submit(String applicant) throws Exception {
		byte[] response = mockMvc.perform(post("/api/applications").with(httpBasic(applicant, "applicant"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"animalId\":" + luna + "}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("SUBMITTED"))
			.andReturn().getResponse().getContentAsByteArray();
		return json.readTree(response).get("id").asLong();
	}

	/** Staff starts the review, records a Passed home check and approves (SC-03 steps 3 to 5, CHG-1). */
	private void approveAfterReview(long applicationId, String reason) throws Exception {
		mockMvc.perform(post("/api/applications/{id}/review", applicationId).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("IN_REVIEW"));
		mockMvc.perform(put("/api/applications/{id}/home-check", applicationId).with(httpBasic("staff", "staff"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"result\":\"PASSED\",\"note\":\"Home visit done\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.homeCheck.result").value("PASSED"));
		mockMvc.perform(post("/api/applications/{id}/approve", applicationId).with(httpBasic("staff", "staff"))
				.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("reason", reason))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("APPROVED"));
	}

	private MockHttpServletResponse finalizeAtSignal(long applicationId, String manager, CountDownLatch ready,
			CountDownLatch start) throws Exception {
		ready.countDown();
		if (!start.await(10, TimeUnit.SECONDS)) {
			throw new IllegalStateException("Concurrent finalization start signal timed out");
		}
		return mockMvc.perform(post("/api/applications/{id}/finalize", applicationId).with(httpBasic(manager, "manager")))
			.andReturn().getResponse();
	}

	private void assertFinalState(long finalized, long closed) {
		assertThat(jdbc.queryForObject("SELECT status FROM pet WHERE id = ?", String.class, luna)).isEqualTo("ADOPTED");
		assertThat(jdbc.queryForList("SELECT id, status, status_reason FROM adoption_application WHERE animal_id = ? ORDER BY id",
				luna)).containsExactlyInAnyOrder(
						Map.of("id", finalized, "status", "FINALIZED", "status_reason",
								ApplicationFinalizationService.FINALIZED_REASON),
						Map.of("id", closed, "status", "CLOSED", "status_reason",
								ApplicationFinalizationService.CLOSED_REASON));
	}

	/** The four committed changes of one application, newest first, as Staff sees them. */
	private void expectApplicationHistory(long applicationId, String lastStatus, String lastActor, String lastReason,
			String applicant, String approvalReason) throws Exception {
		mockMvc.perform(get("/api/applications/{id}/history", applicationId).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(4))
			.andExpect(jsonPath("$[0].previousStatus").value("APPROVED"))
			.andExpect(jsonPath("$[0].newStatus").value(lastStatus))
			.andExpect(jsonPath("$[0].actorUsername").value(lastActor))
			.andExpect(jsonPath("$[0].reason").value(lastReason))
			.andExpect(jsonPath("$[0].occurredAt").isNotEmpty())
			.andExpect(jsonPath("$[1].previousStatus").value("IN_REVIEW"))
			.andExpect(jsonPath("$[1].newStatus").value("APPROVED"))
			.andExpect(jsonPath("$[1].actorUsername").value("staff"))
			.andExpect(jsonPath("$[1].reason").value(approvalReason))
			.andExpect(jsonPath("$[2].previousStatus").value("SUBMITTED"))
			.andExpect(jsonPath("$[2].newStatus").value("IN_REVIEW"))
			.andExpect(jsonPath("$[2].actorUsername").value("staff"))
			.andExpect(jsonPath("$[3].previousStatus").value(nullValue()))
			.andExpect(jsonPath("$[3].newStatus").value("SUBMITTED"))
			.andExpect(jsonPath("$[3].actorUsername").value(applicant));
	}

	private List<Map<String, Object>> rejectionsFor(long applicationId) {
		return jdbc.queryForList("""
				SELECT u.username AS actor, r.reason FROM finalization_rejection r JOIN app_user u ON r.actor_id = u.id
				WHERE r.application_id = ?
				""", applicationId);
	}

	/** Luna, her applications and their history: everything a rejected request must leave unchanged. */
	private Snapshot snapshot() {
		return new Snapshot(
				jdbc.queryForMap("SELECT * FROM pet WHERE id = ?", luna),
				jdbc.queryForList("SELECT * FROM adoption_application WHERE animal_id = ? ORDER BY id", luna),
				jdbc.queryForList("""
						SELECT * FROM status_change WHERE animal_id = ? OR application_id IN
						(SELECT id FROM adoption_application WHERE animal_id = ?) ORDER BY id
						""", luna, luna));
	}

	private record Snapshot(Map<String, Object> animal, List<Map<String, Object>> applications,
			List<Map<String, Object>> history) {
	}

}
