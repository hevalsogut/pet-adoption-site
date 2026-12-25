package com.petadoption.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HTTP Basic security for the REST API.
 *
 * <p>The health check and the API documentation are public. Every other request needs a login.
 * Endpoints restrict roles with {@code @PreAuthorize}, for example {@code @PreAuthorize("hasRole('MANAGER')")}.
 * A request without valid credentials gets 401; a logged-in user without the role gets 403.
 * Users come from the app_user table ({@link DatabaseUserDetailsService}).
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
				// Animal writes (PET-32, PET-34). Checked here rather than with @PreAuthorize, so a forbidden
				// user gets 403 before the request body is validated (which would give 400).
				.requestMatchers(HttpMethod.POST, "/api/animals", "/api/animals/*/unavailable",
						"/api/animals/*/available").hasAnyRole("STAFF", "MANAGER")
				.requestMatchers(HttpMethod.PUT, "/api/animals/*").hasAnyRole("STAFF", "MANAGER")
				// Submitting an application (PET-36), for the same reason.
				.requestMatchers(HttpMethod.POST, "/api/applications").hasRole("APPLICANT")
				// Withdrawing an own application (PET-37), for the same reason.
				.requestMatchers(HttpMethod.POST, "/api/applications/*/withdraw").hasRole("APPLICANT")
				.requestMatchers(HttpMethod.POST, "/api/applications/*/approve", "/api/applications/*/reject")
					.hasAnyRole("STAFF", "MANAGER")
				.requestMatchers(HttpMethod.PUT, "/api/applications/*/home-check").hasAnyRole("STAFF", "MANAGER")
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

}
