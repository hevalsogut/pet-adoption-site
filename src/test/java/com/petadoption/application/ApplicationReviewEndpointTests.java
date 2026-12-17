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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccount;
import com.petadoption.security.UserAccountRepository;

/** Staff or a Manager starts the review of a Submitted application (FR-05). Each test rolls back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApplicationReviewEndpointTests {

	private static final String START_REVIEW = "/api/applications/{id}/review";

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

	private Animal animal;

	private UserAccount applicant;

	@BeforeEach
	void setUp() {
		animal = animals.save(new Animal("Luna", "DOG", null, null, null));
		applicant = users.findByUsername("applicant").orElseThrow();
	}

	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void staffAndManagerMoveASubmittedApplicationToInReview(String user) throws Exception {
		Long id = applicationIn(ApplicationStatus.SUBMITTED);

		mockMvc.perform(post(START_REVIEW, id).with(httpBasic(user, user)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.status").value("IN_REVIEW"));

		assertThat(storedStatus(id)).isEqualTo("IN_REVIEW");
		assertThat(history(id)).singleElement().satisfies(entry -> {
			assertThat(entry).containsEntry("previous_status", "SUBMITTED")
				.containsEntry("new_status", "IN_REVIEW")
				.containsEntry("actor", user);
			assertThat(entry.get("occurred_at")).isNotNull();
		});
	}

	@ParameterizedTest
	@EnumSource(value = ApplicationStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "SUBMITTED")
	void everyOtherSourceStateIsRejectedAndNothingChanges(ApplicationStatus source) throws Exception {
		Long id = applicationIn(source);

		mockMvc.perform(post(START_REVIEW, id).with(httpBasic("staff", "staff")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("An application cannot change from " + source + " to IN_REVIEW."));

		assertThat(storedStatus(id)).isEqualTo(source.name());
		assertThat(history(id)).isEmpty();
	}

	@Test
	void applicantCannotStartAReview() throws Exception {
		Long id = applicationIn(ApplicationStatus.SUBMITTED);

		mockMvc.perform(post(START_REVIEW, id).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isForbidden());

		assertThat(storedStatus(id)).isEqualTo("SUBMITTED");
		assertThat(history(id)).isEmpty();
	}

	@Test
	void requestsWithoutValidCredentialsGetUnauthorized() throws Exception {
		Long id = applicationIn(ApplicationStatus.SUBMITTED);

		mockMvc.perform(post(START_REVIEW, id)).andExpect(status().isUnauthorized());
		mockMvc.perform(post(START_REVIEW, id).with(httpBasic("staff", "wrong-password")))
			.andExpect(status().isUnauthorized());

		assertThat(storedStatus(id)).isEqualTo("SUBMITTED");
	}

	@Test
	void unknownApplicationGetsNotFound() throws Exception {
		mockMvc.perform(post(START_REVIEW, Long.MAX_VALUE).with(httpBasic("staff", "staff")))
			.andExpect(status().isNotFound());
	}

	private Long applicationIn(ApplicationStatus status) {
		return applications.saveAndFlush(TestApplications.inStatus(animal, applicant, status)).getId();
	}

	// The request runs in the test's transaction, so write pending changes before reading through JDBC.
	private String storedStatus(Long id) {
		entityManager.flush();
		return jdbcTemplate.queryForObject("SELECT status FROM adoption_application WHERE id = ?", String.class, id);
	}

	private List<Map<String, Object>> history(Long id) {
		entityManager.flush();
		return jdbcTemplate.queryForList("""
				SELECT s.previous_status, s.new_status, s.occurred_at, u.username AS actor
				FROM status_change s JOIN app_user u ON u.id = s.actor_id
				WHERE s.application_id = ?
				""", id);
	}

}
