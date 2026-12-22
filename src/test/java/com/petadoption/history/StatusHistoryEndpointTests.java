package com.petadoption.history;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.animal.AnimalStatus;
import com.petadoption.application.AdoptionApplication;
import com.petadoption.application.AdoptionApplicationRepository;
import com.petadoption.application.ApplicationStatus;
import com.petadoption.security.UserAccount;
import com.petadoption.security.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StatusHistoryEndpointTests {

	private static final String APPLICATION_HISTORY = "/api/applications/{id}/history";
	private static final String ANIMAL_HISTORY = "/api/animals/{id}/history";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private AdoptionApplicationRepository applications;

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private StatusHistoryService history;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	private Animal animal;
	private AdoptionApplication application;
	private UserAccount applicant;
	private UserAccount staff;

	@BeforeEach
	void setUp() {
		animal = animals.save(new Animal("Luna", "DOG", null, null, null));
		applicant = users.findByUsername("applicant").orElseThrow();
		staff = users.findByUsername("staff").orElseThrow();
		application = applications.save(new AdoptionApplication(animal, applicant));
		jdbcTemplate.update("""
				INSERT INTO app_user (username, password_hash, role)
				SELECT 'other-applicant', password_hash, role FROM app_user WHERE id = ?
				""", applicant.getId());
	}

	@Test
	void applicationOwnerSeesSubmissionReviewAndApprovalNewestFirst() throws Exception {
		asActor("applicant", "ROLE_APPLICANT", () -> history.recordApplicationSubmitted(application));
		asActor("staff", "ROLE_STAFF", () -> {
			history.changeApplicationStatus(application, ApplicationStatus.IN_REVIEW, "Review started");
			history.changeApplicationStatus(application, ApplicationStatus.APPROVED, "Home check passed");
		});
		// Equal timestamps must still give a deterministic order.
		jdbcTemplate.update("UPDATE status_change SET occurred_at = ? WHERE application_id = ?",
				LocalDateTime.of(2026, 12, 16, 10, 0), application.getId());
		// Reload the fixture timestamps written directly through JDBC.
		entityManager.flush();
		entityManager.clear();

		mockMvc.perform(get(APPLICATION_HISTORY, application.getId()).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(3))
			.andExpect(jsonPath("$[0].previousStatus").value("IN_REVIEW"))
			.andExpect(jsonPath("$[0].newStatus").value("APPROVED"))
			.andExpect(jsonPath("$[0].actorId").value(staff.getId().intValue()))
			.andExpect(jsonPath("$[0].occurredAt").value("2026-12-16T10:00:00"))
			.andExpect(jsonPath("$[0].reason").value("Home check passed"))
			.andExpect(jsonPath("$[1].newStatus").value("IN_REVIEW"))
			.andExpect(jsonPath("$[2].newStatus").value("SUBMITTED"))
			.andExpect(jsonPath("$[2].previousStatus").value(nullValue()));
	}

	@Test
	void staffCanReadAnotherUsersApplicationHistory() throws Exception {
		asActor("applicant", "ROLE_APPLICANT", () -> history.recordApplicationSubmitted(application));

		mockMvc.perform(get(APPLICATION_HISTORY, application.getId()).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].newStatus").value("SUBMITTED"));
	}

	/** CHG-3: Staff and Managers see who acted by name, next to the id. */
	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void staffAndManagersSeeWhoActedByUsernameInApplicationHistory(String reader) throws Exception {
		recordSubmissionAndReviewStart();

		mockMvc.perform(get(APPLICATION_HISTORY, application.getId()).with(httpBasic(reader, reader)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].actorUsername").value("staff"))
			.andExpect(jsonPath("$[0].actorId").value(staff.getId().intValue()))
			.andExpect(jsonPath("$[1].actorUsername").value("applicant"))
			.andExpect(jsonPath("$[1].actorId").value(applicant.getId().intValue()));
	}

	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void staffAndManagersSeeWhoActedByUsernameInAnimalHistory(String reader) throws Exception {
		asActor("staff", "ROLE_STAFF",
				() -> history.changeAnimalStatus(animal, AnimalStatus.UNAVAILABLE, "Vet request"));

		mockMvc.perform(get(ANIMAL_HISTORY, animal.getId()).with(httpBasic(reader, reader)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].actorUsername").value("staff"))
			.andExpect(jsonPath("$[0].actorId").value(staff.getId().intValue()));
	}

	/** CHG-3: the usernames of shelter employees are not shown to Applicants. */
	@Test
	void applicantDoesNotSeeUsernamesInTheirOwnApplicationHistory() throws Exception {
		recordSubmissionAndReviewStart();

		mockMvc.perform(get(APPLICATION_HISTORY, application.getId()).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].actorId").value(staff.getId().intValue()))
			.andExpect(jsonPath("$[*].actorUsername").doesNotHaveJsonPath());
	}

	@Test
	void managerReadsAnimalHistoryInTimestampOrder() throws Exception {
		asActor("staff", "ROLE_STAFF", () -> {
			history.changeAnimalStatus(animal, AnimalStatus.UNAVAILABLE, "Vet request");
			history.changeAnimalStatus(animal, AnimalStatus.AVAILABLE, "Vet cleared");
		});
		jdbcTemplate.update("""
				UPDATE status_change SET occurred_at = ? WHERE animal_id = ? AND new_status = ?
				""", LocalDateTime.of(2026, 12, 16, 12, 0), animal.getId(), "AVAILABLE");
		jdbcTemplate.update("""
				UPDATE status_change SET occurred_at = ? WHERE animal_id = ? AND new_status = ?
				""", LocalDateTime.of(2026, 12, 16, 13, 0), animal.getId(), "UNAVAILABLE");
		entityManager.flush();
		entityManager.clear();

		mockMvc.perform(get(ANIMAL_HISTORY, animal.getId()).with(httpBasic("manager", "manager")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].newStatus").value("UNAVAILABLE"))
			.andExpect(jsonPath("$[0].reason").value("Vet request"))
			.andExpect(jsonPath("$[1].newStatus").value("AVAILABLE"));
	}

	@Test
	void anotherApplicantGetsNotFoundForApplicationHistory() throws Exception {
		mockMvc.perform(get(APPLICATION_HISTORY, application.getId())
				.with(httpBasic("other-applicant", "applicant")))
			.andExpect(status().isNotFound());
	}

	@Test
	void applicantCannotReadAnimalHistory() throws Exception {
		mockMvc.perform(get(ANIMAL_HISTORY, animal.getId()).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isForbidden());
	}

	@Test
	void staffGetsNotFoundForUnknownSubjectsAndAnEmptyListForKnownWithoutHistory() throws Exception {
		mockMvc.perform(get(APPLICATION_HISTORY, Long.MAX_VALUE).with(httpBasic("staff", "staff")))
			.andExpect(status().isNotFound());
		mockMvc.perform(get(ANIMAL_HISTORY, Long.MAX_VALUE).with(httpBasic("staff", "staff")))
			.andExpect(status().isNotFound());
		mockMvc.perform(get(ANIMAL_HISTORY, animal.getId()).with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void anonymousRequestsAreRejected() throws Exception {
		mockMvc.perform(get(APPLICATION_HISTORY, application.getId())).andExpect(status().isUnauthorized());
		mockMvc.perform(get(ANIMAL_HISTORY, animal.getId())).andExpect(status().isUnauthorized());
	}

	private void recordSubmissionAndReviewStart() {
		asActor("applicant", "ROLE_APPLICANT", () -> history.recordApplicationSubmitted(application));
		asActor("staff", "ROLE_STAFF",
				() -> history.changeApplicationStatus(application, ApplicationStatus.IN_REVIEW, "Review started"));
	}

	private void asActor(String username, String authority, Runnable operation) {
		SecurityContext original = SecurityContextHolder.getContext();
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(new TestingAuthenticationToken(username, "", authority));
		SecurityContextHolder.setContext(context);
		try {
			operation.run();
		} finally {
			SecurityContextHolder.setContext(original);
		}
	}

}
