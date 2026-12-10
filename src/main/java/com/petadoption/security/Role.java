package com.petadoption.security;

/**
 * The three roles of the adoption workflow (FR-09). Spring Security sees them as ROLE_APPLICANT,
 * ROLE_STAFF and ROLE_MANAGER, so endpoints can use {@code hasRole("STAFF")}.
 */
public enum Role {
	APPLICANT,
	STAFF,
	MANAGER
}
