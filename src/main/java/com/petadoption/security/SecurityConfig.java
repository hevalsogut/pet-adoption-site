package com.petadoption.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HTTP Basic security for the REST API.
 *
 * <p>The health check and the API documentation are public. Every other request needs a login.
 * Endpoints restrict roles with {@code @PreAuthorize}, for example {@code @PreAuthorize("hasRole('MANAGER')")}.
 * A request without valid credentials gets 401; a logged-in user without the role gets 403.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	private static final String[] PUBLIC_PATHS = {
		"/actuator/health",
		"/actuator/health/**",
		"/swagger-ui.html",
		"/swagger-ui/**",
		"/v3/api-docs",
		"/v3/api-docs/**",
		"/error"
	};

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(PUBLIC_PATHS).permitAll()
				.anyRequest().authenticated())
			.httpBasic(Customizer.withDefaults())
			// Stateless REST API with HTTP Basic: no session cookie, so CSRF protection is not needed.
			.csrf(csrf -> csrf.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	/** Synthetic accounts, one per role, until real user accounts exist. Passwords come from configuration. */
	@Bean
	UserDetailsService userDetailsService(PasswordEncoder encoder,
			@Value("${app.security.users.applicant.password}") String applicantPassword,
			@Value("${app.security.users.staff.password}") String staffPassword,
			@Value("${app.security.users.manager.password}") String managerPassword) {
		return new InMemoryUserDetailsManager(
				User.withUsername("applicant").password(encoder.encode(applicantPassword))
					.roles(Role.APPLICANT.name()).build(),
				User.withUsername("staff").password(encoder.encode(staffPassword))
					.roles(Role.STAFF.name()).build(),
				User.withUsername("manager").password(encoder.encode(managerPassword))
					.roles(Role.MANAGER.name()).build());
	}

}
