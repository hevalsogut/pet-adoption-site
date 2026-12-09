package com.petadoption.security;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Shows who is logged in, so a user can check their login in Swagger UI. */
@RestController
@RequestMapping("/api/me")
@Tag(name = "Account")
public class CurrentUserController {

	@GetMapping
	@Operation(summary = "Show the logged-in user and their roles")
	public CurrentUser currentUser(Authentication authentication) {
		List<String> roles = authentication.getAuthorities().stream()
			.map(GrantedAuthority::getAuthority)
			.filter(authority -> authority.startsWith("ROLE_"))
			.map(authority -> authority.substring("ROLE_".length()))
			.toList();
		return new CurrentUser(authentication.getName(), roles);
	}

	public record CurrentUser(String username, List<String> roles) {
	}

}
