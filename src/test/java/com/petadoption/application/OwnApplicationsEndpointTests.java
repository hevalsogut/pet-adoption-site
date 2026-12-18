package com.petadoption.application;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccount;
import com.petadoption.security.UserAccountRepository;

/**
 * An Applicant lists their own applications with the current status and any closing reason, and reads
 * one of them (FR-04, PET-38). Another Applicant's application is never shown. Each test rolls back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OwnApplicationsEndpointTests {

	private static final String MY_APPLICATIONS = "/api/applications/mine";

	private static final String ONE_APPLICATION = "/api/applications/{id}";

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

	private Animal milo;

	private UserAccount applicant;

	private UserAccount otherApplicant;

	@BeforeEach
	void setUp() {
		luna = animals.save(new Animal("Luna", "DOG", null, null, null));
		milo = animals.save(new Animal("Milo", "CAT", null, null, null));
		applicant = users.findByUsername("applicant").orElseThrow();
		jdbcTemplate.update("""
				INSERT INTO app_user (username, password_hash, role)
				SELECT 'other-applicant', password_hash, role FROM app_user WHERE id = ?
				""", applicant.getId());
		otherApplicant = users.findByUsername("other-applicant").orElseThrow();
	}

	@Test
	void applicantListsOwnApplicationsNewestFirstWithStatusAndClosingReason() throws Exception {
		Long closed = saved(luna, applicant, ApplicationStatus.CLOSED, LocalDateTime.of(2026, 12, 15, 9, 0));
		Long submitted = saved(milo, applicant, ApplicationStatus.SUBMITTED, LocalDateTime.of(2026, 12, 16, 9, 0));

		mockMvc.perform(get(MY_APPLICATIONS).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].id").value(submitted))
			.andExpect(jsonPath("$[0].animalId").value(milo.getId()))
			.andExpect(jsonPath("$[0].status").value("SUBMITTED"))
			.andExpect(jsonPath("$[0].statusReason").doesNotExist())
			.andExpect(jsonPath("$[0].submittedAt").value("2026-12-16T09:00:00"))
			.andExpect(jsonPath("$[1].id").value(closed))
			.andExpect(jsonPath("$[1].animalId").value(luna.getId()))
			.andExpect(jsonPath("$[1].status").value("CLOSED"))
			.andExpect(jsonPath("$[1].statusReason").value("animal placed"));
	}

	@Test
	void sameSubmissionTimeIsOrderedByNewestIdFirst() throws Exception {
		LocalDateTime sameTime = LocalDateTime.of(2026, 12, 16, 9, 0);
		Long first = saved(luna, applicant, ApplicationStatus.SUBMITTED, sameTime);
		Long second = saved(milo, applicant, ApplicationStatus.SUBMITTED, sameTime);

		mockMvc.perform(get(MY_APPLICATIONS).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].id").value(second))
			.andExpect(jsonPath("$[1].id").value(first));
	}

	@Test
	void listNeverContainsAnotherApplicantsApplications() throws Exception {
		Long own = saved(luna, applicant, ApplicationStatus.IN_REVIEW, LocalDateTime.of(2026, 12, 16, 9, 0));
		saved(luna, otherApplicant, ApplicationStatus.SUBMITTED, LocalDateTime.of(2026, 12, 16, 10, 0));
		saved(milo, otherApplicant, ApplicationStatus.REJECTED, LocalDateTime.of(2026, 12, 16, 11, 0));

		mockMvc.perform(get(MY_APPLICATIONS).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(own));
	}

	@Test
	void applicantWithoutApplicationsGetsAnEmptyList() throws Exception {
		saved(luna, otherApplicant, ApplicationStatus.SUBMITTED, LocalDateTime.of(2026, 12, 16, 9, 0));

		mockMvc.perform(get(MY_APPLICATIONS).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
	}

	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void onlyApplicantsHaveOwnApplications(String user) throws Exception {
		mockMvc.perform(get(MY_APPLICATIONS).with(httpBasic(user, user)))
			.andExpect(status().isForbidden());
	}

	@Test
	void ownerReadsOneApplicationWithItsReason() throws Exception {
		Long id = saved(luna, applicant, ApplicationStatus.REJECTED, LocalDateTime.of(2026, 12, 16, 9, 0));

		mockMvc.perform(get(ONE_APPLICATION, id).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.animalId").value(luna.getId()))
			.andExpect(jsonPath("$.status").value("REJECTED"))
			.andExpect(jsonPath("$.statusReason").value("No garden for a large dog"))
			.andExpect(jsonPath("$.submittedAt").value("2026-12-16T09:00:00"));
	}

	@Test
	void anotherApplicantGetsNotFoundForAnApplicationTheyDoNotOwn() throws Exception {
		Long id = saved(luna, otherApplicant, ApplicationStatus.SUBMITTED, LocalDateTime.of(2026, 12, 16, 9, 0));

		// 404, not 403, so an applicant cannot learn which application ids exist (NFR-01).
		mockMvc.perform(get(ONE_APPLICATION, id).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isNotFound());
	}

	@ParameterizedTest
	@ValueSource(strings = { "staff", "manager" })
	void staffAndManagerReadAnyApplication(String user) throws Exception {
		Long id = saved(luna, applicant, ApplicationStatus.IN_REVIEW, LocalDateTime.of(2026, 12, 16, 9, 0));

		mockMvc.perform(get(ONE_APPLICATION, id).with(httpBasic(user, user)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.status").value("IN_REVIEW"))
			.andExpect(jsonPath("$.statusReason").value("Review started"));
	}

	@Test
	void unknownApplicationGetsNotFound() throws Exception {
		mockMvc.perform(get(ONE_APPLICATION, Long.MAX_VALUE).with(httpBasic("staff", "staff")))
			.andExpect(status().isNotFound());
	}

	@Test
	void requestsWithoutValidCredentialsGetUnauthorized() throws Exception {
		Long id = saved(luna, applicant, ApplicationStatus.SUBMITTED, LocalDateTime.of(2026, 12, 16, 9, 0));

		mockMvc.perform(get(MY_APPLICATIONS)).andExpect(status().isUnauthorized());
		mockMvc.perform(get(ONE_APPLICATION, id)).andExpect(status().isUnauthorized());
		mockMvc.perform(get(MY_APPLICATIONS).with(httpBasic("applicant", "wrong-password")))
			.andExpect(status().isUnauthorized());
	}

	/** Saves an application in the given status with a fixed submission time, written through JDBC. */
	private Long saved(Animal animal, UserAccount owner, ApplicationStatus status, LocalDateTime submittedAt) {
		Long id = applications.saveAndFlush(TestApplications.inStatus(animal, owner, status)).getId();
		jdbcTemplate.update("UPDATE adoption_application SET submitted_at = ? WHERE id = ?", submittedAt, id);
		// Reload the timestamp written through JDBC.
		entityManager.clear();
		return id;
	}

}
