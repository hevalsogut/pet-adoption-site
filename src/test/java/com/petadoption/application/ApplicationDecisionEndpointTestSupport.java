package com.petadoption.application;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
abstract class ApplicationDecisionEndpointTestSupport {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private AdoptionApplicationRepository applications;

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private TransactionTemplate transactions;

	@Autowired
	protected JdbcTemplate jdbc;

	protected Long animalId;
	protected Long applicationId;

	@BeforeEach
	void createApplication() {
		transactions.executeWithoutResult(transaction -> {
			Animal animal = animals.save(new Animal("Luna", "DOG", null, null, null));
			animalId = animal.getId();
			AdoptionApplication application = new AdoptionApplication(animal,
					users.findByUsername("applicant").orElseThrow());
			application.changeStatus(ApplicationStatus.IN_REVIEW, "Initial review");
			applicationId = applications.save(application).getId();
		});
	}

	@AfterEach
	void deleteFixture() {
		if (applicationId != null) {
			jdbc.update("DELETE FROM finalization_rejection WHERE application_id = ?", applicationId);
			jdbc.update("DELETE FROM status_change WHERE application_id = ? OR animal_id = ?", applicationId, animalId);
			jdbc.update("DELETE FROM adoption_application WHERE id = ?", applicationId);
			jdbc.update("DELETE FROM pet WHERE id = ?", animalId);
		}
	}

	protected ResultActions decide(String action, String username, String json) throws Exception {
		return mockMvc.perform(post("/api/applications/{id}/" + action, applicationId)
				.with(httpBasic(username, username)).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	protected ResultActions recordHomeCheck(String username, String json) throws Exception {
		return mockMvc.perform(put("/api/applications/{id}/home-check", applicationId)
			.with(httpBasic(username, username)).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	/** Posts the action without a request body, as the endpoints that take none expect. */
	protected ResultActions perform(String action, String username) throws Exception {
		return mockMvc.perform(post("/api/applications/{id}/" + action, applicationId)
				.with(httpBasic(username, username)));
	}

	protected void setApplicationFixtureStatus(ApplicationStatus status) {
		Boolean finalizedSlot = status == ApplicationStatus.FINALIZED ? Boolean.TRUE : null;
		jdbc.update("UPDATE adoption_application SET status = ?, finalized_slot = ? WHERE id = ?",
				status.name(), finalizedSlot, applicationId);
	}

	protected String applicationStatus() {
		return jdbc.queryForObject("SELECT status FROM adoption_application WHERE id = ?", String.class, applicationId);
	}

	protected String animalStatus() {
		return jdbc.queryForObject("SELECT status FROM pet WHERE id = ?", String.class, animalId);
	}

	protected List<Map<String, Object>> historyEntries() {
		return jdbc.queryForList("""
				SELECT s.*, u.username AS actor FROM status_change s JOIN app_user u ON u.id = s.actor_id
				WHERE s.application_id = ? OR s.animal_id = ? ORDER BY s.id
				""", applicationId, animalId);
	}

}
