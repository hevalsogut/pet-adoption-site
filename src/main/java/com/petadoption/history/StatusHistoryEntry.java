package com.petadoption.history;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Public history fields. The actor is referenced by ID without serializing the user account. The
 * actor's username is included only in responses for Staff or Managers (CHG-3).
 */
public record StatusHistoryEntry(
		Long id,
		String previousStatus,
		String newStatus,
		Long actorId,
		@JsonInclude(JsonInclude.Include.NON_NULL) String actorUsername,
		LocalDateTime occurredAt,
		String reason) {

	static StatusHistoryEntry from(StatusChange change, boolean includeActorUsername) {
		return new StatusHistoryEntry(change.getId(), change.getPreviousStatus(), change.getNewStatus(),
				change.getActor().getId(), includeActorUsername ? change.getActor().getUsername() : null,
				change.getOccurredAt(), change.getReason());
	}

}
