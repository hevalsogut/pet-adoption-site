package com.petadoption.history;

import java.time.LocalDateTime;

/** Public history fields. The actor is referenced by ID without serializing the user account. */
public record StatusHistoryEntry(Long id, String previousStatus, String newStatus, Long actorId,
		LocalDateTime occurredAt, String reason) {

	static StatusHistoryEntry from(StatusChange change) {
		return new StatusHistoryEntry(change.getId(), change.getPreviousStatus(), change.getNewStatus(),
				change.getActor().getId(), change.getOccurredAt(), change.getReason());
	}

}
