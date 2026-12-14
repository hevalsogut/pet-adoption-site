package com.petadoption.application;

import java.util.EnumSet;
import java.util.Set;

/**
 * Status of an adoption application, with the transitions allowed by the application state model
 * (docs/models/application-state.puml). Stored by name; the adoption_application_status_valid
 * constraint in V5 must list the same values.
 */
public enum ApplicationStatus {
	SUBMITTED,
	IN_REVIEW,
	APPROVED,
	REJECTED,
	WITHDRAWN,
	CLOSED,
	FINALIZED;

	/**
	 * Whether the state model allows a change from this status to the given one. Staying in the same
	 * status is not a transition. Who may make a change (applicant, staff, manager) is checked by the
	 * endpoints, not here.
	 */
	public boolean canChangeTo(ApplicationStatus newStatus) {
		return switch (this) {
			// The owner withdraws before approval; any open application closes when another one finalizes.
			case SUBMITTED -> newStatus == IN_REVIEW || newStatus == WITHDRAWN || newStatus == CLOSED;
			case IN_REVIEW -> newStatus == APPROVED || newStatus == REJECTED || newStatus == WITHDRAWN
					|| newStatus == CLOSED;
			case APPROVED -> newStatus == FINALIZED || newStatus == CLOSED;
			case REJECTED, WITHDRAWN, CLOSED, FINALIZED -> false;
		};
	}

	/**
	 * Whether the application is still open: Submitted, In Review or Approved. Open applications for an
	 * animal are closed with the reason "animal placed" when another application for it is finalized.
	 */
	public boolean isOpen() {
		return this == SUBMITTED || this == IN_REVIEW || this == APPROVED;
	}

	/** The open statuses, for repository queries. */
	public static Set<ApplicationStatus> openStatuses() {
		return EnumSet.of(SUBMITTED, IN_REVIEW, APPROVED);
	}

}
