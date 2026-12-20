package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;

import com.petadoption.animal.Animal;
import com.petadoption.animal.AnimalRepository;
import com.petadoption.security.UserAccount;
import com.petadoption.security.UserAccountRepository;

/**
 * Finalizing A closes B, so a finalization locks more than one application. Approval and finalization
 * must lock the animal first and then the applications, or "finalize A" (animal held, waiting for B)
 * and "approve B" (B held, waiting for the animal) deadlock (architecture decision D1, PET-44). Each
 * round races the two requests; neither may fail with anything but the expected 409, and the end state
 * is always the same.
 */
@SpringBootTest
class FinalizationLockOrderConcurrencyTests {

	private static final int ROUNDS = 10;

	@Autowired
	private ApplicationFinalizationService finalizations;

	@Autowired
	private ApplicationDecisionService decisions;

	@Autowired
	private AnimalRepository animals;

	@Autowired
	private AdoptionApplicationRepository applications;

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private TransactionTemplate transactions;

	@Autowired
	private JdbcTemplate jdbc;

	private final List<Long> animalIds = new ArrayList<>();

	@AfterEach
	void deleteRows() {
		for (Long animalId : animalIds) {
			jdbc.update("DELETE FROM status_change WHERE animal_id = ? OR application_id IN "
					+ "(SELECT id FROM adoption_application WHERE animal_id = ?)", animalId, animalId);
			jdbc.update("DELETE FROM adoption_application WHERE animal_id = ?", animalId);
			jdbc.update("DELETE FROM pet WHERE id = ?", animalId);
		}
		jdbc.update("DELETE FROM app_user WHERE username = 'lock-order-b'");
	}

	@Test
	void finalizingAWhileBIsApprovedNeverDeadlocksAndAlwaysClosesB() throws Exception {
		jdbc.update("""
				INSERT INTO app_user (username, password_hash, role)
				SELECT 'lock-order-b', password_hash, role FROM app_user WHERE username = 'applicant'
				""");
		UserAccount applicantA = users.findByUsername("applicant").orElseThrow();
		UserAccount applicantB = users.findByUsername("lock-order-b").orElseThrow();
		Long staffId = users.findByUsername("staff").orElseThrow().getId();

		for (int round = 0; round < ROUNDS; round++) {
			Animal luna = animals.save(new Animal("Luna " + round, "DOG", null, null, null));
			animalIds.add(luna.getId());
			jdbc.update("UPDATE pet SET status = 'ON_HOLD' WHERE id = ?", luna.getId());
			Long a = application(luna, applicantA, ApplicationStatus.APPROVED);
			Long b = application(luna, applicantB, ApplicationStatus.IN_REVIEW);
			jdbc.update("""
					UPDATE adoption_application SET home_check_result = 'PASSED', home_check_note = 'Secure garden',
					    home_check_recorded_by = ?, home_check_recorded_at = CURRENT_TIMESTAMP WHERE id = ?
					""", staffId, b);

			CountDownLatch start = new CountDownLatch(1);
			CompletableFuture<Outcome> finalizeA = CompletableFuture
				.supplyAsync(() -> attempt("manager", "ROLE_MANAGER", start, ignored -> finalizations.finalizeApplication(a)));
			CompletableFuture<Outcome> approveB = CompletableFuture
				.supplyAsync(() -> attempt("staff", "ROLE_STAFF", start, ignored -> decisions.approve(b, "Suitable home")));
			start.countDown();

			assertThat(finalizeA.get(20, TimeUnit.SECONDS)).as("round %d: finalize A", round).isEqualTo(Outcome.SUCCEEDED);
			// Approve B either ran first (B Approved, then closed by the finalization) or second (B already
			// Closed, so the state model refuses it with 409). Anything else, such as a deadlock, fails.
			assertThat(approveB.get(20, TimeUnit.SECONDS)).as("round %d: approve B", round)
				.isIn(Outcome.SUCCEEDED, Outcome.REFUSED);

			assertThat(jdbc.queryForObject("SELECT status FROM adoption_application WHERE id = ?", String.class, a))
				.as("round %d: A", round).isEqualTo("FINALIZED");
			assertThat(jdbc.queryForObject("SELECT status FROM adoption_application WHERE id = ?", String.class, b))
				.as("round %d: B", round).isEqualTo("CLOSED");
			assertThat(jdbc.queryForObject("SELECT status_reason FROM adoption_application WHERE id = ?",
					String.class, b)).isEqualTo("animal placed");
			assertThat(jdbc.queryForObject("SELECT status FROM pet WHERE id = ?", String.class, luna.getId()))
				.isEqualTo("ADOPTED");
		}
	}

	private Long application(Animal animal, UserAccount owner, ApplicationStatus status) {
		return transactions.execute(transaction -> applications
			.save(TestApplications.inStatus(animals.findById(animal.getId()).orElseThrow(), owner, status))
			.getId());
	}

	private enum Outcome {
		SUCCEEDED, REFUSED, FAILED
	}

	/** Runs the action as the given user once the start signal is given. */
	private Outcome attempt(String username, String role, CountDownLatch start, Consumer<Void> action) {
		SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(username, "", role));
		try {
			start.await();
			action.accept(null);
			return Outcome.SUCCEEDED;
		}
		catch (InvalidApplicationStatusTransitionException | HomeCheckConflictException exception) {
			return Outcome.REFUSED;
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			return Outcome.FAILED;
		}
		catch (RuntimeException exception) {
			// For example a deadlock or lock timeout reported by the database.
			return Outcome.FAILED;
		}
		finally {
			SecurityContextHolder.clearContext();
		}
	}

}
