package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class ApplicationHomeCheckEndpointTests extends ApplicationDecisionEndpointTestSupport {

	private static final String HOME_CHECK = "/api/applications/{id}/home-check";
	private static final String PASSED = "{\"result\":\"PASSED\",\"note\":\"Secure garden\"}";
	private static final String FAILED = "{\"result\":\"FAILED\",\"note\":\"Fence needs repair\"}";
	private static final String APPROVAL_REASON = "{\"reason\":\"Suitable home\"}";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void approvingWithoutAHomeCheckChangesNothing() throws Exception {
		decide("approve", "staff", APPROVAL_REASON)
			.andExpect(status().isConflict())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.title").value("Application not accepted"))
			.andExpect(jsonPath("$.detail").value("A passed home check is required before approval."));
		assertStillInReview();
	}

	@Test
	void failedHomeCheckBlocksApprovalWithoutRejectingTheApplication() throws Exception {
		recordHomeCheck("staff", FAILED).andExpect(status().isOk());
		decide("approve", "staff", APPROVAL_REASON)
			.andExpect(status().isConflict())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.title").value("Application not accepted"))
			.andExpect(jsonPath("$.detail").value("A passed home check is required before approval."));
		assertStillInReview();
	}

	@ParameterizedTest
	@ValueSource(strings = {"staff", "manager"})
	void authorizedReviewerStoresResultNoteActorAndTime(String actor) throws Exception {
		recordHomeCheck(actor, PASSED)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(applicationId))
			.andExpect(jsonPath("$.status").value("IN_REVIEW"))
			.andExpect(jsonPath("$.homeCheck.result").value("PASSED"))
			.andExpect(jsonPath("$.homeCheck.note").value("Secure garden"))
			.andExpect(jsonPath("$.homeCheck.recordedBy").value(actor))
			.andExpect(jsonPath("$.homeCheck.recordedAt").isNotEmpty());
		assertThat(jdbc.queryForMap("""
				SELECT a.home_check_result AS result, a.home_check_note AS note,
				       u.username AS username, a.home_check_recorded_at AS recorded_at
				FROM adoption_application a JOIN app_user u ON a.home_check_recorded_by = u.id
				WHERE a.id = ?
				""", applicationId))
			.containsEntry("result", "PASSED")
			.containsEntry("note", "Secure garden")
			.containsEntry("username", actor)
			.hasEntrySatisfying("recorded_at", value -> assertThat(value).isNotNull());
		assertStillInReview();
	}

	@Test
	void aPassedReplacementAllowsApproval() throws Exception {
		recordHomeCheck("staff", FAILED).andExpect(status().isOk());
		recordHomeCheck("manager", PASSED)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.homeCheck.result").value("PASSED"))
			.andExpect(jsonPath("$.homeCheck.note").value("Secure garden"))
			.andExpect(jsonPath("$.homeCheck.recordedBy").value("manager"));
		decide("approve", "staff", APPROVAL_REASON).andExpect(status().isOk());
		assertThat(applicationStatus()).isEqualTo("APPROVED");
		assertThat(animalStatus()).isEqualTo("ON_HOLD");
		assertThat(historyEntries()).hasSize(2);
	}

	@Test
	void aFailedReplacementSupersedesAnEarlierPass() throws Exception {
		recordHomeCheck("staff", PASSED).andExpect(status().isOk());
		recordHomeCheck("manager", FAILED).andExpect(status().isOk());
		decide("approve", "manager", APPROVAL_REASON)
			.andExpect(status().isConflict())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.title").value("Application not accepted"))
			.andExpect(jsonPath("$.detail").value("A passed home check is required before approval."));
		assertStillInReview();
	}

	@Test
	void rejectionStillWorksAfterAFailedHomeCheck() throws Exception {
		recordHomeCheck("staff", FAILED).andExpect(status().isOk());
		decide("reject", "manager", "{\"reason\":\"Fence needs repair\"}").andExpect(status().isOk());
		assertThat(applicationStatus()).isEqualTo("REJECTED");
		assertThat(animalStatus()).isEqualTo("AVAILABLE");
		assertThat(historyEntries()).hasSize(1);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{\"note\":\"Secure garden\"}", "{\"result\":\"PASSED\"}",
		"{\"result\":\"PASSED\",\"note\":\"  \"}", "{\"result\":\"UNKNOWN\",\"note\":\"Checked\"}",
		"{\"result\":0,\"note\":\"Checked\"}"
	})
	void invalidRequestDoesNotReplaceAnExistingResult(String json) throws Exception {
		recordHomeCheck("staff", FAILED).andExpect(status().isOk());
		recordHomeCheck("manager", json).andExpect(status().isBadRequest());
		assertThat(jdbc.queryForObject("SELECT home_check_result FROM adoption_application WHERE id = ?",
				String.class, applicationId)).isEqualTo("FAILED");
		assertStillInReview();
	}

	@Test
	void onlyAuthorizedRolesCanRecordAndReadTheHomeCheck() throws Exception {
		recordHomeCheck("applicant", "{}").andExpect(status().isForbidden());
		recordHomeCheck("staff", PASSED).andExpect(status().isOk());
		mockMvc.perform(get("/api/applications/{id}", applicationId).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.homeCheck").doesNotExist());
		mockMvc.perform(get("/api/applications/{id}", applicationId).with(httpBasic("manager", "manager")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.homeCheck.result").value("PASSED"))
			.andExpect(jsonPath("$.homeCheck.note").value("Secure garden"));
		assertStillInReview();
	}

	@Test
	void anonymousRequestIsUnauthorized() throws Exception {
		mockMvc.perform(put(HOME_CHECK, applicationId).contentType(MediaType.APPLICATION_JSON).content(PASSED))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void unknownApplicationReturnsNotFound() throws Exception {
		mockMvc.perform(put(HOME_CHECK, Long.MAX_VALUE).with(httpBasic("staff", "staff"))
			.contentType(MediaType.APPLICATION_JSON).content(PASSED))
			.andExpect(status().isNotFound());
	}

	@ParameterizedTest
	@ValueSource(strings = {"SUBMITTED", "APPROVED", "REJECTED", "WITHDRAWN", "CLOSED", "FINALIZED"})
	void recordingOutsideInReviewChangesNothing(String state) throws Exception {
		jdbc.update("UPDATE adoption_application SET status = ? WHERE id = ?", state, applicationId);
		recordHomeCheck("staff", PASSED)
			.andExpect(status().isConflict())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.title").value("Application not accepted"))
			.andExpect(jsonPath("$.detail").value("A home check can only be recorded for an application in review."));
		assertThat(applicationStatus()).isEqualTo(state);
		assertThat(jdbc.queryForObject("SELECT home_check_result FROM adoption_application WHERE id = ?",
				String.class, applicationId)).isNull();
		assertThat(historyEntries()).isEmpty();
	}

	private void assertStillInReview() {
		assertThat(applicationStatus()).isEqualTo("IN_REVIEW");
		assertThat(animalStatus()).isEqualTo("AVAILABLE");
		assertThat(historyEntries()).isEmpty();
	}

}
