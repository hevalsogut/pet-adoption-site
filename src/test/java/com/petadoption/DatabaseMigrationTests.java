package com.petadoption;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Rolls back each test so its rows do not leak into the shared in-memory database.
@SpringBootTest
@Transactional
class DatabaseMigrationTests {

	@Autowired
	private Flyway flyway;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void allMigrationsAreApplied() {
		assertThat(flyway.info().pending()).isEmpty();
		assertThat(flyway.info().current()).isNotNull();
	}

	@Test
	void petTableAcceptsAndReturnsRows() {
		jdbcTemplate.update("INSERT INTO pet (name, species) VALUES (?, ?)", "Boncuk", "CAT");

		String status = jdbcTemplate.queryForObject(
				"SELECT status FROM pet WHERE name = ?", String.class, "Boncuk");

		assertThat(status).isEqualTo("AVAILABLE");
	}

}
