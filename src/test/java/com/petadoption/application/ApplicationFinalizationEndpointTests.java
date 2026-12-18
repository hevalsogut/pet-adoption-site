package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/**
 * A Manager finalizes an Approved application (PET-43, FR-06): the application becomes Finalized and
 * the animal Adopted, in one transaction with both history entries. Closing the other open
 * applications is PET-44; a second finalization for the same animal is PET-45.
 */
class ApplicationFinalizationEndpointTests extends ApplicationDecisionEndpointTestSupport {

	private static final String FINALIZE = "finalize";

	@Autowired
	private MockMvc mockMvc;

	/** The fixture starts In Review with an Available animal; approval puts it here. */
	@BeforeEach
	void approve() {
		jdbc.update("UPDATE adoption_application SET status = 'APPROVED', status_reason = 'Home check passed' WHERE id = ?",
				applicationId);
		jdbc.update("UPDATE pet SET status = 'ON_HOLD' WHERE id = ?", animalId);
	}

	@Test
	void managerFinalizesTheApplicationAndAdoptsTheAnimal() throws Exception {
		perform(FINALIZE, "manager")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(applicationId))
			.andExpect(jsonPath("$.status").value("FINALIZED"))
			.andExpect(jsonPath("$.animalId").value(animalId))
			.andExpect(jsonPath("$.animalStatus").value("ADOPTED"));
		assertThat(applicationStatus()).isEqualTo("FINALIZED");
		assertThat(animalStatus()).isEqualTo("ADOPTED");
	}

	@Test
	void finalizationRecordsBothChangesWithTheManagerAsActor() throws Exception {
		perform(FINALIZE, "manager").andExpect(status().isOk());
		assertThat(historyEntries()).satisfiesExactly(
				entry -> {
					assertThat(entry).containsEntry("application_id", applicationId)
						.containsEntry("previous_status", "APPROVED").containsEntry("new_status", "FINALIZED")
						.containsEntry("actor", "manager");
					assertThat(entry.get("occurred_at")).isNotNull();
				},
				entry -> assertThat(entry).containsEntry("animal_id", animalId)
					.containsEntry("previous_status", "ON_HOLD").containsEntry("new_status", "ADOPTED")
					.containsEntry("actor", "manager"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"staff", "applicant"})
	void onlyTheManagerCanFinalize(String user) throws Exception {
		perform(FINALIZE, user).andExpect(status().isForbidden());
		assertNothingChanged();
	}

	@Test
	void withoutCredentialsTheRequestIsUnauthorized() throws Exception {
		mockMvc.perform(post("/api/applications/{id}/finalize", applicationId)).andExpect(status().isUnauthorized());
		assertNothingChanged();
	}

	@ParameterizedTest
	@ValueSource(strings = {"SUBMITTED", "IN_REVIEW", "REJECTED", "WITHDRAWN", "CLOSED"})
	void onlyAnApprovedApplicationCanBeFinalized(String applicationStatus) throws Exception {
		jdbc.update("UPDATE adoption_application SET status = ? WHERE id = ?", applicationStatus, applicationId);
		perform(FINALIZE, "manager").andExpect(status().isConflict());
		assertThat(applicationStatus()).isEqualTo(applicationStatus);
		assertThat(animalStatus()).isEqualTo("ON_HOLD");
		assertThat(historyEntries()).isEmpty();
	}

	@Test
	void finalizingTwiceReturnsConflictAndChangesNothingMore() throws Exception {
		perform(FINALIZE, "manager").andExpect(status().isOk());
		perform(FINALIZE, "manager").andExpect(status().isConflict());
		assertThat(applicationStatus()).isEqualTo("FINALIZED");
		assertThat(animalStatus()).isEqualTo("ADOPTED");
		assertThat(historyEntries()).hasSize(2);
	}

	/**
	 * The application change is made first; if the animal cannot become Adopted, the whole transaction
	 * rolls back, so the application stays Approved and no history is left behind.
	 */
	@ParameterizedTest
	@ValueSource(strings = {"AVAILABLE", "UNAVAILABLE", "ADOPTED"})
	void animalThatIsNotOnHoldRollsBackApplicationAndHistory(String animalStatus) throws Exception {
		jdbc.update("UPDATE pet SET status = ? WHERE id = ?", animalStatus, animalId);
		perform(FINALIZE, "manager").andExpect(status().isConflict());
		assertThat(applicationStatus()).isEqualTo("APPROVED");
		assertThat(animalStatus()).isEqualTo(animalStatus);
		assertThat(historyEntries()).isEmpty();
	}

	@Test
	void unknownApplicationIsNotFound() throws Exception {
		mockMvc.perform(post("/api/applications/{id}/finalize", Long.MAX_VALUE).with(httpBasic("manager", "manager")))
			.andExpect(status().isNotFound());
		assertNothingChanged();
	}

	private void assertNothingChanged() {
		assertThat(applicationStatus()).isEqualTo("APPROVED");
		assertThat(animalStatus()).isEqualTo("ON_HOLD");
		assertThat(historyEntries()).isEmpty();
	}

}
