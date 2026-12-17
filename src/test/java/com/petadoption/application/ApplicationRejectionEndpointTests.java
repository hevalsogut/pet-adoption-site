package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class ApplicationRejectionEndpointTests extends ApplicationDecisionEndpointTestSupport {

	private static final String REJECT = "reject";
	private static final String REASON = "{\"reason\":\"Home check failed\"}";

	@ParameterizedTest
	@ValueSource(strings = {"staff", "manager"})
	void rejectionRecordsTheDecisionAndLeavesTheAnimalOnHold(String user) throws Exception {
		jdbc.update("UPDATE pet SET status = 'ON_HOLD' WHERE id = ?", animalId);

		decide(REJECT, user, REASON)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("REJECTED"))
			.andExpect(jsonPath("$.statusReason").value("Home check failed"));

		assertThat(applicationStatus()).isEqualTo("REJECTED");
		assertThat(animalStatus()).isEqualTo("ON_HOLD");
		assertThat(historyEntries()).singleElement().satisfies(entry -> {
			assertThat(entry).containsEntry("application_id", applicationId)
				.containsEntry("previous_status", "IN_REVIEW").containsEntry("new_status", "REJECTED")
				.containsEntry("actor", user).containsEntry("reason", "Home check failed");
			assertThat(entry.get("occurred_at")).isNotNull();
		});
	}

	@ParameterizedTest
	@ValueSource(strings = {"{}", "{\"reason\":\"   \"}"})
	void missingOrBlankReasonSavesNothing(String body) throws Exception {
		decide(REJECT, "staff", body).andExpect(status().isBadRequest());
		assertThat(applicationStatus()).isEqualTo("IN_REVIEW");
		assertThat(animalStatus()).isEqualTo("AVAILABLE");
		assertThat(historyEntries()).isEmpty();
	}

	@Test
	void applicantIsForbiddenEvenWithoutAReason() throws Exception {
		decide(REJECT, "applicant", "{}").andExpect(status().isForbidden());
		assertThat(applicationStatus()).isEqualTo("IN_REVIEW");
		assertThat(historyEntries()).isEmpty();
	}

	@ParameterizedTest
	@EnumSource(value = ApplicationStatus.class, names = "IN_REVIEW", mode = EnumSource.Mode.EXCLUDE)
	void statusOtherThanInReviewReturnsConflict(ApplicationStatus origin) throws Exception {
		jdbc.update("UPDATE adoption_application SET status = ? WHERE id = ?", origin.name(), applicationId);
		decide(REJECT, "staff", REASON).andExpect(status().isConflict());
		assertThat(applicationStatus()).isEqualTo(origin.name());
		assertThat(animalStatus()).isEqualTo("AVAILABLE");
		assertThat(historyEntries()).isEmpty();
	}

}
