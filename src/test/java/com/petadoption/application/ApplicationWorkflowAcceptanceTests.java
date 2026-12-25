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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccountRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** PET-68 acceptance scenarios SC-01 (through On Hold) and SC-02 (steps 1 to 5) from docs/SRS.md. */
@SpringBootTest
@AutoConfigureMockMvc
class ApplicationWorkflowAcceptanceTests {

	private static final String REASON = "The shelter approved the placement review";
	private static final String APPROVAL = "{\"reason\":\"" + REASON + "\"}";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper json;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private JdbcTemplate jdbc;

	private Long animalId;

	@BeforeEach
	void createAvailableAnimal() {
		animalId = animals.save(new Animal("Acceptance dog", "DOG", null, null, null)).getId();
	}

	@AfterEach
	void deleteScenarioRows() {
		if (animalId != null) {
			jdbc.update("""
					DELETE FROM status_change WHERE animal_id = ? OR application_id IN
					(SELECT id FROM adoption_application WHERE animal_id = ?)
					""", animalId, animalId);
			jdbc.update("DELETE FROM adoption_application WHERE animal_id = ?", animalId);
			jdbc.update("DELETE FROM pet WHERE id = ?", animalId);
		}
	}

	@Test
	void sc01ApplicantSubmitsAndStaffApprovesWithCompleteHistory() throws Exception {
		long applicationId = submitApplication();
		int applicantId = users.findByUsername("applicant").orElseThrow().getId().intValue();
		int staffId = users.findByUsername("staff").orElseThrow().getId().intValue();

		startReview(applicationId);
		mockMvc.perform(put("/api/applications/{id}/home-check", applicationId)
				.with(httpBasic("staff", "staff")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"result\":\"PASSED\",\"note\":\"Secure garden verified\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("IN_REVIEW"))
			.andExpect(jsonPath("$.homeCheck.result").value("PASSED"));
		approve(applicationId, "staff", APPROVAL)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("APPROVED"))
			.andExpect(jsonPath("$.statusReason").value(REASON));

		mockMvc.perform(get("/api/applications/{id}", applicationId).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("APPROVED"))
			.andExpect(jsonPath("$.statusReason").value(REASON));
		mockMvc.perform(get("/api/animals/{id}", animalId).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ON_HOLD"));

		mockMvc.perform(get("/api/applications/{id}/history", applicationId).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(3))
			.andExpect(jsonPath("$[0].previousStatus").value("IN_REVIEW"))
			.andExpect(jsonPath("$[0].newStatus").value("APPROVED"))
			.andExpect(jsonPath("$[0].actorId").value(staffId))
			.andExpect(jsonPath("$[0].reason").value(REASON))
			.andExpect(jsonPath("$[0].occurredAt").isNotEmpty())
			.andExpect(jsonPath("$[1].previousStatus").value("SUBMITTED"))
			.andExpect(jsonPath("$[1].newStatus").value("IN_REVIEW"))
			.andExpect(jsonPath("$[1].actorId").value(staffId))
			.andExpect(jsonPath("$[1].reason").value(nullValue()))
			.andExpect(jsonPath("$[1].occurredAt").isNotEmpty())
			.andExpect(jsonPath("$[2].previousStatus").value(nullValue()))
			.andExpect(jsonPath("$[2].newStatus").value("SUBMITTED"))
			.andExpect(jsonPath("$[2].actorId").value(applicantId))
			.andExpect(jsonPath("$[2].reason").value(nullValue()))
			.andExpect(jsonPath("$[2].occurredAt").isNotEmpty());

		mockMvc.perform(get("/api/animals/{id}/history", animalId).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].previousStatus").value("AVAILABLE"))
			.andExpect(jsonPath("$[0].newStatus").value("ON_HOLD"))
			.andExpect(jsonPath("$[0].actorId").value(staffId))
			.andExpect(jsonPath("$[0].reason").value(REASON))
			.andExpect(jsonPath("$[0].occurredAt").isNotEmpty());
	}

	@Test
	void sc02RejectedRequestsPreserveTheStateAndHistoryAtEachStep() throws Exception {
		long applicationId = submitApplication();
		WorkflowSnapshot submitted = snapshot();
		assertThat(submitted.applications()).singleElement().satisfies(row ->
			assertThat(row).containsEntry("status", "SUBMITTED"));

		submit().andExpect(status().isConflict());
		assertThat(snapshot()).isEqualTo(submitted);

		approve(applicationId, "applicant", APPROVAL).andExpect(status().isForbidden());
		assertThat(snapshot()).isEqualTo(submitted);

		approve(applicationId, "staff", APPROVAL).andExpect(status().isConflict());
		assertThat(snapshot()).isEqualTo(submitted);

		startReview(applicationId);
		WorkflowSnapshot inReview = snapshot();
		assertThat(inReview.applications()).singleElement().satisfies(row ->
			assertThat(row).containsEntry("status", "IN_REVIEW"));
		assertThat(inReview.animal()).isEqualTo(submitted.animal()).containsEntry("status", "AVAILABLE");
		assertThat(inReview.history()).hasSize(2);
		assertThat(inReview.history().get(0)).isEqualTo(submitted.history().get(0));
		assertThat(inReview.history().get(1))
			.containsEntry("previous_status", "SUBMITTED")
			.containsEntry("new_status", "IN_REVIEW")
			.containsEntry("actor_id", users.findByUsername("staff").orElseThrow().getId());

		approve(applicationId, "staff", "{}").andExpect(status().isBadRequest());
		assertThat(snapshot()).isEqualTo(inReview);
	}

	private ResultActions submit() throws Exception {
		return mockMvc.perform(post("/api/applications").with(httpBasic("applicant", "applicant"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"animalId\":" + animalId + "}"));
	}

	private long submitApplication() throws Exception {
		byte[] response = submit().andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.animalId").value(animalId))
			.andExpect(jsonPath("$.status").value("SUBMITTED"))
			.andReturn().getResponse().getContentAsByteArray();
		return json.readTree(response).get("id").asLong();
	}

	private void startReview(long applicationId) throws Exception {
		mockMvc.perform(post("/api/applications/{id}/review", applicationId).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("IN_REVIEW"));
	}

	private ResultActions approve(long applicationId, String user, String body) throws Exception {
		return mockMvc.perform(post("/api/applications/{id}/approve", applicationId).with(httpBasic(user, user))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private WorkflowSnapshot snapshot() {
		return new WorkflowSnapshot(
				jdbc.queryForMap("SELECT * FROM pet WHERE id = ?", animalId),
				jdbc.queryForList("SELECT * FROM adoption_application WHERE animal_id = ? ORDER BY id", animalId),
				jdbc.queryForList("""
						SELECT * FROM status_change WHERE animal_id = ? OR application_id IN
						(SELECT id FROM adoption_application WHERE animal_id = ?) ORDER BY id
						""", animalId, animalId));
	}

	private record WorkflowSnapshot(Map<String, Object> animal, List<Map<String, Object>> applications,
			List<Map<String, Object>> history) {
	}

}
