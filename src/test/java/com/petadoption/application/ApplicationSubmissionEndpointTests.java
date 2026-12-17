package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.animal.AnimalStatus;
import com.petadoption.security.UserAccount;
import com.petadoption.security.UserAccountRepository;

/** An Applicant submits an application for an Available animal (FR-03, CR-1). Each test rolls back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApplicationSubmissionEndpointTests {

	private static final String APPLICATIONS = "/api/applications";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private AdoptionApplicationRepository applications;

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private UserAccount applicant;

	@BeforeEach
	void setUp() {
		applicant = users.findByUsername("applicant").orElseThrow();
	}

	@Test
	void applicantSubmitsAnApplicationForAnAvailableAnimal() throws Exception {
		Animal animal = animalIn(AnimalStatus.AVAILABLE);

		mockMvc.perform(submit(animal.getId()).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.animalId").value(animal.getId()))
			.andExpect(jsonPath("$.status").value("SUBMITTED"))
			.andExpect(jsonPath("$.submittedAt").isNotEmpty());

		List<Map<String, Object>> stored = applicationRows(animal);
		assertThat(stored).singleElement().satisfies(row -> assertThat(row)
			.containsEntry("applicant_id", applicant.getId())
			.containsEntry("status", "SUBMITTED"));
		Long applicationId = (Long) stored.get(0).get("id");
		assertThat(historyRows(applicationId)).singleElement().satisfies(entry -> {
			assertThat(entry.get("previous_status")).isNull();
			assertThat(entry).containsEntry("new_status", "SUBMITTED")
				.containsEntry("actor_id", applicant.getId());
			assertThat(entry.get("reason")).isNull();
		});
	}

	@ParameterizedTest
	@EnumSource(value = AnimalStatus.class, names = { "ON_HOLD", "ADOPTED", "UNAVAILABLE" })
	void submittingForAnAnimalThatIsNotAvailableIsRejectedAndStoresNothing(AnimalStatus animalStatus)
			throws Exception {
		Animal animal = animalIn(animalStatus);

		mockMvc.perform(submit(animal.getId()).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Animal " + animal.getId() + " is not available for adoption."));

		assertThat(applicationRows(animal)).isEmpty();
		assertThat(allApplicationHistoryRows()).isZero();
	}

	@ParameterizedTest
	@EnumSource(value = ApplicationStatus.class, names = { "SUBMITTED", "IN_REVIEW", "APPROVED" })
	void aSecondOpenApplicationForTheSameAnimalIsRejectedAndStoresNothing(ApplicationStatus openStatus)
			throws Exception {
		Animal animal = animalIn(AnimalStatus.AVAILABLE);
		applications.saveAndFlush(TestApplications.inStatus(animal, applicant, openStatus));

		mockMvc.perform(submit(animal.getId()).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail")
				.value("You already have an open application for animal " + animal.getId() + "."));

		assertThat(applicationRows(animal)).hasSize(1);
		assertThat(allApplicationHistoryRows()).isZero();
	}

	@ParameterizedTest
	@EnumSource(value = ApplicationStatus.class, names = { "REJECTED", "WITHDRAWN", "CLOSED" })
	void applicantMayApplyAgainWhenTheirEarlierApplicationIsNoLongerOpen(ApplicationStatus endedStatus)
			throws Exception {
		Animal animal = animalIn(AnimalStatus.AVAILABLE);
		applications.saveAndFlush(TestApplications.inStatus(animal, applicant, endedStatus));

		mockMvc.perform(submit(animal.getId()).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("SUBMITTED"));

		assertThat(applicationRows(animal)).hasSize(2);
	}

	@Test
	void anotherApplicantsOpenApplicationDoesNotBlockASubmission() throws Exception {
		Animal animal = animalIn(AnimalStatus.AVAILABLE);
		jdbcTemplate.update("""
				INSERT INTO app_user (username, password_hash, role)
				SELECT 'other-applicant', password_hash, role FROM app_user WHERE id = ?
				""", applicant.getId());
		UserAccount other = users.findByUsername("other-applicant").orElseThrow();
		applications.saveAndFlush(new AdoptionApplication(animal, other));

		mockMvc.perform(submit(animal.getId()).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isCreated());

		assertThat(applicationRows(animal)).hasSize(2);
	}

	@Test
	void unknownAnimalGetsNotFoundAndStoresNothing() throws Exception {
		mockMvc.perform(submit(Long.MAX_VALUE).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isNotFound());

		assertThat(allApplicationHistoryRows()).isZero();
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM adoption_application WHERE applicant_id = ?",
				Long.class, applicant.getId())).isZero();
	}

	@Test
	void missingAnimalIdIsABadRequest() throws Exception {
		mockMvc.perform(post(APPLICATIONS).contentType(MediaType.APPLICATION_JSON).content("{}")
				.with(httpBasic("applicant", "applicant")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.animalId").value("is required"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void onlyApplicantsCanSubmit(String user) throws Exception {
		Animal animal = animalIn(AnimalStatus.AVAILABLE);

		mockMvc.perform(submit(animal.getId()).with(httpBasic(user, user)))
			.andExpect(status().isForbidden());

		assertThat(applicationRows(animal)).isEmpty();
	}

	@Test
	void requestsWithoutValidCredentialsGetUnauthorized() throws Exception {
		Animal animal = animalIn(AnimalStatus.AVAILABLE);

		mockMvc.perform(submit(animal.getId())).andExpect(status().isUnauthorized());
		mockMvc.perform(submit(animal.getId()).with(httpBasic("applicant", "wrong-password")))
			.andExpect(status().isUnauthorized());

		assertThat(applicationRows(animal)).isEmpty();
	}

	private static MockHttpServletRequestBuilder submit(Long animalId) {
		return post(APPLICATIONS).contentType(MediaType.APPLICATION_JSON)
			.content("{\"animalId\": " + animalId + "}");
	}

	/** Saves an animal in the given status, using only transitions the animal state model allows. */
	private Animal animalIn(AnimalStatus status) {
		Animal animal = new Animal("Luna", "DOG", null, null, null);
		switch (status) {
			case AVAILABLE -> {
				// A new animal is already Available.
			}
			case ON_HOLD -> animal.changeStatus(AnimalStatus.ON_HOLD, "Application approved");
			case ADOPTED -> {
				animal.changeStatus(AnimalStatus.ON_HOLD, "Application approved");
				animal.changeStatus(AnimalStatus.ADOPTED, "Application finalized");
			}
			case UNAVAILABLE -> animal.changeStatus(AnimalStatus.UNAVAILABLE, "Veterinarian request");
		}
		return animals.saveAndFlush(animal);
	}

	private List<Map<String, Object>> applicationRows(Animal animal) {
		return jdbcTemplate.queryForList("SELECT id, applicant_id, status FROM adoption_application WHERE animal_id = ?",
				animal.getId());
	}

	private List<Map<String, Object>> historyRows(Long applicationId) {
		return jdbcTemplate.queryForList("""
				SELECT previous_status, new_status, actor_id, reason FROM status_change WHERE application_id = ?
				""", applicationId);
	}

	private Long allApplicationHistoryRows() {
		return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM status_change WHERE application_id IS NOT NULL",
				Long.class);
	}

}
