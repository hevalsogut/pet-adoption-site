package com.petadoption.animal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.support.TransactionTemplate;

// Not @Transactional: two real transactions must commit, so the rows are deleted afterwards.
// The status change is recorded with the signed-in user as actor (PET-47).
@SpringBootTest
@WithMockUser(username = "staff")
class AnimalConcurrencyTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private AnimalService animalService;

	@Autowired
	private AnimalRepository animalRepository;

	@Autowired
	private TransactionTemplate transactionTemplate;

	private Long id;

	@AfterEach
	void deleteAnimal() {
		jdbcTemplate.update("DELETE FROM status_change WHERE animal_id = ?", id);
		animalRepository.deleteById(id);
	}

	@Test
	void editingDetailsDoesNotUndoAStatusChangeMadeAtTheSameTime() throws Exception {
		id = animalRepository.save(new Animal("Luna", "DOG", null, null, null)).getId();

		CompletableFuture<Void> edit = transactionTemplate.execute(transaction -> {
			animalService.markUnavailable(id, "Veterinarian request");
			animalRepository.flush();
			CompletableFuture<Void> started = CompletableFuture.runAsync(() -> animalService.update(id,
					new AnimalRequest("Luna II", "DOG", null, null, null)));
			pause(); // Lets the edit reach the database before the status change commits.
			return started;
		});
		edit.get(10, TimeUnit.SECONDS);

		Animal stored = animalRepository.findById(id).orElseThrow();
		assertThat(stored.getName()).isEqualTo("Luna II");
		assertThat(stored.getStatus()).isEqualTo(AnimalStatus.UNAVAILABLE);
	}

	private static void pause() {
		try {
			Thread.sleep(300);
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

}
