package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import jakarta.persistence.EntityManager;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccount;
import com.petadoption.security.UserAccountRepository;

/**
 * The owner withdraws their own application with a reason (FR-04, PET-37). The state model allows it only
 * from Submitted and In Review. Each test rolls back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApplicationWithdrawalEndpointTests {

	private static final String WITHDRAW = "/api/applications/{id}/withdraw";

	private static final String REASON = "{\"reason\":\"Moving abroad\"}";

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

	@Autowired
	private EntityManager entityManager;

	private Animal luna;

	private UserAccount applicant;

	private UserAccount otherApplicant;

	@BeforeEach
	void setUp() {
		luna = animals.save(new Animal("Luna", "DOG", null, null, null));
		applicant = users.findByUsername("applicant").orElseThrow();
		jdbcTemplate.update("""
				INSERT INTO app_user (username, password_hash, role)
				SELECT 'other-applicant', password_hash, role FROM app_user WHERE id = ?
				""", applicant.getId());
		otherApplicant = users.findByUsername("other-applicant").orElseThrow();
	}

	@ParameterizedTest
	@EnumSource(value = ApplicationStatus.class, names = { "SUBMITTED", "IN_REVIEW" })
	void ownerWithdrawsAnOpenApplicationWithAReason(ApplicationStatus source) throws Exception {
		Long id = applicationIn(applicant, source);

		withdraw(id, "applicant", REASON)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.animalId").value(luna.getId()))
			.andExpect(jsonPath("$.status").value("WITHDRAWN"))
			.andExpect(jsonPath("$.statusReason").value("Moving abroad"));

		assertThat(storedStatus(id)).isEqualTo("WITHDRAWN");
		assertThat(storedReason(id)).isEqualTo("Moving abroad");
		assertThat(history(id)).singleElement().satisfies(entry -> {
			assertThat(entry).containsEntry("previous_status", source.name())
				.containsEntry("new_status", "WITHDRAWN")
				.containsEntry("reason", "Moving abroad")
				.containsEntry("actor", "applicant");
			assertThat(entry.get("occurred_at")).isNotNull();
		});
	}

	@Test
	void withdrawalDoesNotChangeTheAnimal() throws Exception {
		Long id = applicationIn(applicant, ApplicationStatus.IN_REVIEW);

		withdraw(id, "applicant", REASON).andExpect(status().isOk());

		assertThat(storedAnimalStatus()).isEqualTo("AVAILABLE");
		assertThat(animalHistory()).isEmpty();
	}

	@ParameterizedTest
	@EnumSource(value = ApplicationStatus.class, names = { "APPROVED", "REJECTED", "WITHDRAWN", "CLOSED", "FINALIZED" })
	void otherStatesAreRejectedWithConflictAndNothingChanges(ApplicationStatus source) throws Exception {
		Long id = applicationIn(applicant, source);
		String reasonBefore = storedReason(id);

		withdraw(id, "applicant", REASON)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("An application cannot change from " + source + " to WITHDRAWN."));

		assertThat(storedStatus(id)).isEqualTo(source.name());
		assertThat(storedReason(id)).isEqualTo(reasonBefore);
		assertThat(history(id)).isEmpty();
	}

	@Test
	void anotherApplicantGetsNotFoundAndNothingChanges() throws Exception {
		Long id = applicationIn(otherApplicant, ApplicationStatus.SUBMITTED);

		// 404, not 403, so an applicant cannot learn which application ids exist (NFR-01).
		withdraw(id, "applicant", REASON).andExpect(status().isNotFound());

		assertThat(storedStatus(id)).isEqualTo("SUBMITTED");
		assertThat(history(id)).isEmpty();
	}

	@Test
	void anotherApplicantGetsNotFoundEvenWhenTheStateWouldNotAllowIt() throws Exception {
		Long id = applicationIn(otherApplicant, ApplicationStatus.REJECTED);

		// The ownership check comes first, so the response does not reveal the other application's state.
		withdraw(id, "applicant", REASON).andExpect(status().isNotFound());

		assertThat(storedStatus(id)).isEqualTo("REJECTED");
	}

	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void staffAndManagerCannotWithdrawEvenWithoutABody(String user) throws Exception {
		Long id = applicationIn(applicant, ApplicationStatus.SUBMITTED);

		withdraw(id, user, REASON).andExpect(status().isForbidden());
		withdraw(id, user, "{}").andExpect(status().isForbidden());

		assertThat(storedStatus(id)).isEqualTo("SUBMITTED");
		assertThat(history(id)).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"reason\":\"   \"}" })
	void missingOrBlankReasonSavesNothing(String body) throws Exception {
		Long id = applicationIn(applicant, ApplicationStatus.SUBMITTED);

		withdraw(id, "applicant", body)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.reason").value("is required"));

		assertThat(storedStatus(id)).isEqualTo("SUBMITTED");
		assertThat(history(id)).isEmpty();
	}

	@Test
	void reasonLongerThan500CharactersSavesNothing() throws Exception {
		Long id = applicationIn(applicant, ApplicationStatus.SUBMITTED);

		withdraw(id, "applicant", "{\"reason\":\"" + "x".repeat(501) + "\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.reason").value("must be at most 500 characters"));

		assertThat(storedStatus(id)).isEqualTo("SUBMITTED");
		assertThat(history(id)).isEmpty();
	}

	@Test
	void unknownApplicationGetsNotFound() throws Exception {
		withdraw(Long.MAX_VALUE, "applicant", REASON).andExpect(status().isNotFound());
	}

	@Test
	void requestsWithoutValidCredentialsGetUnauthorized() throws Exception {
		Long id = applicationIn(applicant, ApplicationStatus.SUBMITTED);

		mockMvc.perform(post(WITHDRAW, id).contentType(MediaType.APPLICATION_JSON).content(REASON))
			.andExpect(status().isUnauthorized());
		mockMvc.perform(post(WITHDRAW, id).with(httpBasic("applicant", "wrong-password"))
				.contentType(MediaType.APPLICATION_JSON).content(REASON))
			.andExpect(status().isUnauthorized());

		assertThat(storedStatus(id)).isEqualTo("SUBMITTED");
	}

	@Test
	void afterWithdrawingTheApplicantCanApplyForTheSameAnimalAgain() throws Exception {
		Long id = applicationIn(applicant, ApplicationStatus.SUBMITTED);

		withdraw(id, "applicant", REASON).andExpect(status().isOk());

		// A Withdrawn application is no longer open, so it does not count as a duplicate (FR-03).
		mockMvc.perform(post("/api/applications").with(httpBasic("applicant", "applicant"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"animalId\":" + luna.getId() + "}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("SUBMITTED"));
	}

	private ResultActions withdraw(Long id, String user, String body) throws Exception {
		return mockMvc.perform(post(WITHDRAW, id).with(httpBasic(user, user))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private Long applicationIn(UserAccount owner, ApplicationStatus status) {
		return applications.saveAndFlush(TestApplications.inStatus(luna, owner, status)).getId();
	}

	// The request runs in the test's transaction, so write pending changes before reading through JDBC.
	private String storedStatus(Long id) {
		entityManager.flush();
		return jdbcTemplate.queryForObject("SELECT status FROM adoption_application WHERE id = ?", String.class, id);
	}

	private String storedReason(Long id) {
		entityManager.flush();
		return jdbcTemplate.queryForObject("SELECT status_reason FROM adoption_application WHERE id = ?", String.class,
				id);
	}

	private String storedAnimalStatus() {
		entityManager.flush();
		return jdbcTemplate.queryForObject("SELECT status FROM pet WHERE id = ?", String.class, luna.getId());
	}

	private List<Map<String, Object>> history(Long id) {
		entityManager.flush();
		return jdbcTemplate.queryForList("""
				SELECT s.previous_status, s.new_status, s.reason, s.occurred_at, u.username AS actor
				FROM status_change s JOIN app_user u ON u.id = s.actor_id
				WHERE s.application_id = ?
				""", id);
	}

	private List<Map<String, Object>> animalHistory() {
		entityManager.flush();
		return jdbcTemplate.queryForList("SELECT id FROM status_change WHERE animal_id = ?", luna.getId());
	}

}
