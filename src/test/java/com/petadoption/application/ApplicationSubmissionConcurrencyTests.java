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

import com.petadoption.animal.AnimalRepository;
import com.petadoption.animal.Animal;

// Not @Transactional: both submissions must commit for real, so the rows are deleted afterwards.
@SpringBootTest
class ApplicationSubmissionConcurrencyTests {

	@Autowired
	private ApplicationService applicationService;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long animalId;

	@AfterEach
	void deleteRows() {
		jdbcTemplate.update("""
				DELETE FROM status_change WHERE application_id IN
				    (SELECT id FROM adoption_application WHERE animal_id = ?)
				""", animalId);
		jdbcTemplate.update("DELETE FROM adoption_application WHERE animal_id = ?", animalId);
		animals.deleteById(animalId);
	}

	@Test
	void twoSubmissionsAtTheSameTimeCreateOnlyOneOpenApplication() throws Exception {
		animalId = animals.save(new Animal("Luna", "DOG", null, null, null)).getId();
		CountDownLatch start = new CountDownLatch(1);

		List<CompletableFuture<Boolean>> attempts = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			attempts.add(CompletableFuture.supplyAsync(() -> submitAsApplicant(start)));
		}
		start.countDown();

		long succeeded = 0;
		for (CompletableFuture<Boolean> attempt : attempts) {
			if (attempt.get(10, TimeUnit.SECONDS)) {
				succeeded++;
			}
		}
		assertThat(succeeded).isEqualTo(1);
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM adoption_application WHERE animal_id = ?",
				Long.class, animalId)).isEqualTo(1);
		assertThat(jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM status_change WHERE application_id IN
				    (SELECT id FROM adoption_application WHERE animal_id = ?)
				""", Long.class, animalId)).isEqualTo(1);
	}

	/** True if the submission succeeded, false if it was refused as a duplicate. */
	private boolean submitAsApplicant(CountDownLatch start) {
		SecurityContextHolder.getContext()
			.setAuthentication(new TestingAuthenticationToken("applicant", "", "ROLE_APPLICANT"));
		try {
			start.await();
			applicationService.submit(animalId);
			return true;
		}
		catch (DuplicateOpenApplicationException exception) {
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
