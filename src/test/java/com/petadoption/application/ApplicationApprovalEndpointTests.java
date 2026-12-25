package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ApplicationApprovalEndpointTests extends ApplicationDecisionEndpointTestSupport {

	private static final String APPROVE = "approve";
	private static final String REASON = "{\"reason\":\"Home check passed\"}";
	private static final String PASSED = "{\"result\":\"PASSED\",\"note\":\"Secure garden\"}";

	@ParameterizedTest
	@ValueSource(strings = {"staff", "manager"})
	void approvalChangesBothStatusesAndRecordsTheActor(String user) throws Exception {
		recordHomeCheck("staff", PASSED).andExpect(status().isOk());
		decide(APPROVE, user, REASON)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("APPROVED"));
		assertThat(applicationStatus()).isEqualTo("APPROVED");
		assertThat(animalStatus()).isEqualTo("ON_HOLD");
		assertThat(historyEntries()).satisfiesExactly(
				entry -> {
					assertThat(entry).containsEntry("application_id", applicationId)
						.containsEntry("previous_status", "IN_REVIEW").containsEntry("new_status", "APPROVED")
						.containsEntry("actor", user).containsEntry("reason", "Home check passed");
					assertThat(entry.get("occurred_at")).isNotNull();
				},
				entry -> assertThat(entry).containsEntry("animal_id", animalId)
					.containsEntry("previous_status", "AVAILABLE").containsEntry("new_status", "ON_HOLD")
					.containsEntry("actor", user).containsEntry("reason", "Home check passed"));
	}

	@Test
	void aSecondApprovalOnTheSameAnimalKeepsItsExistingHold() throws Exception {
		recordHomeCheck("staff", PASSED).andExpect(status().isOk());
		jdbc.update("UPDATE pet SET status = 'ON_HOLD' WHERE id = ?", animalId);
		decide(APPROVE, "staff", REASON).andExpect(status().isOk());
		assertThat(applicationStatus()).isEqualTo("APPROVED");
		assertThat(animalStatus()).isEqualTo("ON_HOLD");
		assertThat(historyEntries()).singleElement()
			.satisfies(entry -> assertThat(entry).containsEntry("application_id", applicationId));
	}

	@Test
	void unavailableAnimalRollsBackApplicationAndHistory() throws Exception {
		recordHomeCheck("staff", PASSED).andExpect(status().isOk());
		jdbc.update("UPDATE pet SET status = 'UNAVAILABLE' WHERE id = ?", animalId);
		decide(APPROVE, "staff", REASON).andExpect(status().isConflict());
		assertThat(applicationStatus()).isEqualTo("IN_REVIEW");
		assertThat(animalStatus()).isEqualTo("UNAVAILABLE");
		assertThat(historyEntries()).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = {"{}", "{\"reason\":\"   \"}"})
	void missingOrBlankReasonSavesNothing(String body) throws Exception {
		decide(APPROVE, "staff", body).andExpect(status().isBadRequest());
		assertThat(applicationStatus()).isEqualTo("IN_REVIEW");
		assertThat(animalStatus()).isEqualTo("AVAILABLE");
		assertThat(historyEntries()).isEmpty();
	}

	@Test
	void applicantIsForbiddenEvenWithoutAReason() throws Exception {
		decide(APPROVE, "applicant", "{}").andExpect(status().isForbidden());
		assertThat(historyEntries()).isEmpty();
	}

	@Test
	void submittedApplicationCannotBeApproved() throws Exception {
		jdbc.update("UPDATE adoption_application SET status = 'SUBMITTED' WHERE id = ?", applicationId);
		decide(APPROVE, "staff", REASON).andExpect(status().isConflict());
		assertThat(applicationStatus()).isEqualTo("SUBMITTED");
		assertThat(animalStatus()).isEqualTo("AVAILABLE");
		assertThat(historyEntries()).isEmpty();
	}

}
