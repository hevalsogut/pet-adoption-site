package com.petadoption.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** The user account of whoever is signed in for the current request. */
@Component
public class SignedInUser {

	private final UserAccountRepository users;

	public SignedInUser(UserAccountRepository users) {
		this.users = users;
	}

	/**
	 * Returns the signed-in user's account.
	 *
	 * @throws IllegalStateException if nobody is signed in, or the account no longer exists
	 */
	public UserAccount account() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			throw new IllegalStateException("No user is signed in.");
		}
		return users.findByUsername(authentication.getName())
			.orElseThrow(() -> new IllegalStateException("No account for user " + authentication.getName() + "."));
	}

}
