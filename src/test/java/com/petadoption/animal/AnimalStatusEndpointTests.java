package com.petadoption.animal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Marking an animal unavailable and restoring it (FR-02). Each test rolls back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnimalStatusEndpointTests {

	private static final String REASON = """
			{"reason": "Veterinarian request: recovering from surgery"}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AnimalRepository animalRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void staffAndManagerCanMarkAnAvailableAnimalUnavailable(String user) throws Exception {
		Long id = saved(AnimalStatus.AVAILABLE);

		mockMvc.perform(change(id, "unavailable", REASON).with(httpBasic(user, user)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.status").value("UNAVAILABLE"))
			.andExpect(jsonPath("$.statusReason").value("Veterinarian request: recovering from surgery"));

		assertStored(id, "UNAVAILABLE", "Veterinarian request: recovering from surgery");
		assertThat(history(id)).singleElement().satisfies(entry -> assertThat(entry)
			.containsEntry("previous_status", "AVAILABLE")
			.containsEntry("new_status", "UNAVAILABLE")
			.containsEntry("reason", "Veterinarian request: recovering from surgery")
			.containsEntry("actor", user));
	}

	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void staffAndManagerCanRestoreAnUnavailableAnimal(String user) throws Exception {
		Long id = saved(AnimalStatus.UNAVAILABLE);

		mockMvc.perform(change(id, "available", """
				{"reason": "Recovered"}
				""").with(httpBasic(user, user)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("AVAILABLE"))
			.andExpect(jsonPath("$.statusReason").value("Recovered"));

		assertStored(id, "AVAILABLE", "Recovered");
		assertThat(history(id)).singleElement().satisfies(entry -> assertThat(entry)
			.containsEntry("previous_status", "UNAVAILABLE")
			.containsEntry("new_status", "AVAILABLE")
			.containsEntry("actor", user));
	}

	@ParameterizedTest(name = "{0} animal to {1}")
	@CsvSource({
		"ON_HOLD, unavailable", "ADOPTED, unavailable", "UNAVAILABLE, unavailable",
		"ON_HOLD, available", "ADOPTED, available", "AVAILABLE, available"
	})
	void forbiddenTransitionReturns409AndChangesNothing(AnimalStatus from, String action) throws Exception {
		Long id = saved(from);
		Map<String, Object> before = row(id);

		mockMvc.perform(change(id, action, REASON).with(httpBasic("staff", "staff")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.title").value("Status change not allowed"))
			.andExpect(jsonPath("$.detail").isString());

		assertThat(row(id)).isEqualTo(before);
		assertThat(history(id)).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"reason\": \"  \"}" })
	void missingReasonReturns400AndChangesNothing(String body) throws Exception {
		Long id = saved(AnimalStatus.AVAILABLE);

		mockMvc.perform(change(id, "unavailable", body).with(httpBasic("staff", "staff")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.reason").value("is required"));

		assertStored(id, "AVAILABLE", null);
	}

	@Test
	void reasonLongerThan500CharactersReturns400() throws Exception {
		Long id = saved(AnimalStatus.AVAILABLE);

		mockMvc.perform(change(id, "unavailable", "{\"reason\": \"" + "x".repeat(501) + "\"}")
				.with(httpBasic("staff", "staff")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.reason").value("must be at most 500 characters"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "unavailable", "available" })
	void unknownIdReturns404(String action) throws Exception {
		mockMvc.perform(change(999_999L, action, REASON).with(httpBasic("staff", "staff")))
			.andExpect(status().isNotFound());
	}

	// An empty body would give 400 if the role were checked after validation.
	@ParameterizedTest
	@CsvSource({ "AVAILABLE, unavailable", "UNAVAILABLE, available" })
	void applicantGets403AndNothingChanges(AnimalStatus from, String action) throws Exception {
		Long id = saved(from);
		Map<String, Object> before = row(id);

		mockMvc.perform(change(id, action, "{}").with(httpBasic("applicant", "applicant")))
			.andExpect(status().isForbidden());

		assertThat(row(id)).isEqualTo(before);
		assertThat(history(id)).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "unavailable", "available" })
	void withoutLoginReturns401(String action) throws Exception {
		mockMvc.perform(change(saved(AnimalStatus.AVAILABLE), action, REASON))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void onlyStaffAndManagerSeeTheReason() throws Exception {
		Animal animal = TestAnimals.inStatus("Luna", AnimalStatus.UNAVAILABLE);
		animal.changeStatus(AnimalStatus.AVAILABLE, "Recovered from surgery");
		Long id = animalRepository.saveAndFlush(animal).getId();

		mockMvc.perform(get("/api/animals/{id}", id).with(httpBasic("staff", "staff")))
			.andExpect(jsonPath("$.statusReason").value("Recovered from surgery"));
		mockMvc.perform(get("/api/animals/{id}", id).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.statusReason").doesNotExist());
		mockMvc.perform(get("/api/animals").with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.id == " + id + ")]").isNotEmpty())
			.andExpect(jsonPath("$[*].statusReason").isEmpty());
	}

	private static MockHttpServletRequestBuilder change(Long id, String action, String body) {
		return post("/api/animals/{id}/" + action, id).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private Long saved(AnimalStatus status) {
		return animalRepository.saveAndFlush(TestAnimals.inStatus("Luna", status)).getId();
	}

	private Map<String, Object> row(Long id) {
		animalRepository.flush();
		return jdbcTemplate.queryForMap("SELECT * FROM pet WHERE id = ?", id);
	}

	/** The animal's status history (PET-47), oldest first, with the actor's username. */
	private List<Map<String, Object>> history(Long id) {
		animalRepository.flush();
		return jdbcTemplate.queryForList("""
				SELECT c.previous_status, c.new_status, c.reason, u.username AS actor
				FROM status_change c JOIN app_user u ON u.id = c.actor_id
				WHERE c.animal_id = ? ORDER BY c.id
				""", id);
	}

	private void assertStored(Long id, String status, String reason) {
		assertThat(row(id)).containsEntry("status", status).containsEntry("status_reason", reason);
	}

}
