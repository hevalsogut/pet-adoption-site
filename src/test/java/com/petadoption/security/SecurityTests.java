package com.petadoption.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTests.ManagerOnlyController.class)
class SecurityTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void healthCheckIsPublic() throws Exception {
		mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
	}

	@Test
	void apiDocsArePublic() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.components.securitySchemes.basicAuth.scheme").value("basic"));
	}

	@Test
	void swaggerUiIsPublic() throws Exception {
		mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}

	@Test
	void apiWithoutLoginReturns401() throws Exception {
		mockMvc.perform(get("/api/me"))
			.andExpect(status().isUnauthorized())
			.andExpect(header().exists("WWW-Authenticate"));
	}

	@Test
	void wrongPasswordReturns401() throws Exception {
		mockMvc.perform(get("/api/me").with(httpBasic("staff", "wrong")))
			.andExpect(status().isUnauthorized());
	}

	@ParameterizedTest
	@CsvSource({ "applicant, applicant, APPLICANT", "staff, staff, STAFF", "manager, manager, MANAGER" })
	void eachSyntheticAccountLogsInWithItsRole(String username, String password, String role) throws Exception {
		mockMvc.perform(get("/api/me").with(httpBasic(username, password)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.username").value(username))
			.andExpect(jsonPath("$.roles[0]").value(role));
	}

	@ParameterizedTest
	@CsvSource({ "applicant, applicant", "staff, staff" })
	void roleWithoutPermissionReturns403(String username, String password) throws Exception {
		mockMvc.perform(get("/test/manager-only").with(httpBasic(username, password)))
			.andExpect(status().isForbidden());
	}

	@Test
	void roleWithPermissionIsAllowed() throws Exception {
		mockMvc.perform(get("/test/manager-only").with(httpBasic("manager", "manager")))
			.andExpect(status().isOk());
	}

	/** Exists only in tests, to check that @PreAuthorize role rules are enforced. */
	@TestConfiguration
	@RestController
	static class ManagerOnlyController {

		@GetMapping("/test/manager-only")
		@PreAuthorize("hasRole('MANAGER')")
		String managerOnly() {
			return "ok";
		}

	}

}
