package com.petadoption.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
class UserAccountRepositoryTests {

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void migrationSeedsOneSyntheticUserPerRole() {
		assertThat(users.findAll())
			.extracting(UserAccount::getUsername, UserAccount::getRole)
			.containsExactlyInAnyOrder(
					tuple("applicant", Role.APPLICANT),
					tuple("staff", Role.STAFF),
					tuple("manager", Role.MANAGER));
	}

	@Test
	void passwordsAreStoredAsBcryptHashes() {
		UserAccount staff = users.findByUsername("staff").orElseThrow();

		assertThat(staff.getPasswordHash()).startsWith("{bcrypt}").doesNotContain("staff");
		assertThat(passwordEncoder.matches("staff", staff.getPasswordHash())).isTrue();
	}

}
