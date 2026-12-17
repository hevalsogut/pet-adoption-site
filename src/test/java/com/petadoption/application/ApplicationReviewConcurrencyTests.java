package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccountRepository;

// Not @Transactional: both requests must commit for real, so the rows are deleted afterwards.
@SpringBootTest
class ApplicationReviewConcurrencyTests {

	@Autowired
	private ApplicationReviewService reviews;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private AdoptionApplicationRepository applications;

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long animalId;

	private Long applicationId;

	@AfterEach
	void deleteRows() {
		jdbcTemplate.update("DELETE FROM status_change WHERE application_id = ?", applicationId);
		jdbcTemplate.update("DELETE FROM adoption_application WHERE id = ?", applicationId);
		animals.deleteById(animalId);
	}

	@Test
	void twoStaffStartingTheSameReviewAtOnceMoveItOnlyOnce() throws Exception {
		Animal animal = animals.save(new Animal("Luna", "DOG", null, null, null));
		animalId = animal.getId();
		applicationId = applications
			.save(new AdoptionApplication(animal, users.findByUsername("applicant").orElseThrow()))
			.getId();
		CountDownLatch start = new CountDownLatch(1);

		List<CompletableFuture<Boolean>> attempts = new ArrayList<>();
		for (String user : List.of("staff", "manager")) {
			attempts.add(CompletableFuture.supplyAsync(() -> startReviewAs(user, start)));
		}
		start.countDown();

		long succeeded = 0;
		for (CompletableFuture<Boolean> attempt : attempts) {
			if (attempt.get(10, TimeUnit.SECONDS)) {
				succeeded++;
			}
		}
		assertThat(succeeded).isEqualTo(1);
		assertThat(jdbcTemplate.queryForObject("SELECT status FROM adoption_application WHERE id = ?",
				String.class, applicationId)).isEqualTo("IN_REVIEW");
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM status_change WHERE application_id = ?",
				Long.class, applicationId)).isEqualTo(1);
	}

	/** True if this request started the review, false if it was refused because it had already started. */
	private boolean startReviewAs(String username, CountDownLatch start) {
		SecurityContextHolder.getContext()
			.setAuthentication(new TestingAuthenticationToken(username, "", "ROLE_STAFF"));
		try {
			start.await();
			reviews.startReview(applicationId);
			return true;
		}
		catch (InvalidApplicationStatusTransitionException exception) {
			return false;
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(exception);
		}
		finally {
			SecurityContextHolder.clearContext();
		}
	}

}
