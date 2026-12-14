package com.petadoption.history;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

import com.petadoption.animal.Animal;
import com.petadoption.application.AdoptionApplication;
import com.petadoption.security.UserAccount;

/**
 * One entry of the status history (FR-08), for exactly one animal or one application. Entries are
 * never changed after they are written. Mapped to the status_change table from V6. Create entries
 * through {@link StatusHistoryService} only.
 */
@Entity
@Immutable
@Table(name = "status_change")
public class StatusChange {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "animal_id", updatable = false)
	private Animal animal;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "application_id", updatable = false)
	private AdoptionApplication application;

	@Column(name = "previous_status", length = 20, updatable = false)
	private String previousStatus;

	@Column(name = "new_status", nullable = false, length = 20, updatable = false)
	private String newStatus;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "actor_id", nullable = false, updatable = false)
	private UserAccount actor;

	@Column(name = "occurred_at", nullable = false, updatable = false)
	private LocalDateTime occurredAt;

	@Column(length = 500, updatable = false)
	private String reason;

	protected StatusChange() {
		// For JPA.
	}

	private StatusChange(Animal animal, AdoptionApplication application, String previousStatus, String newStatus,
			UserAccount actor, String reason) {
		this.animal = animal;
		this.application = application;
		this.previousStatus = previousStatus;
		this.newStatus = newStatus;
		this.actor = actor;
		this.reason = reason;
	}

	static StatusChange ofAnimal(Animal animal, Enum<?> previousStatus, Enum<?> newStatus, UserAccount actor,
			String reason) {
		return new StatusChange(animal, null, previousStatus.name(), newStatus.name(), actor, reason);
	}

	/** {@code previousStatus} is null for the submission, the application's first entry. */
	static StatusChange ofApplication(AdoptionApplication application, Enum<?> previousStatus, Enum<?> newStatus,
			UserAccount actor, String reason) {
		return new StatusChange(null, application, previousStatus == null ? null : previousStatus.name(),
				newStatus.name(), actor, reason);
	}

	@PrePersist
	void onCreate() {
		if (occurredAt == null) {
			occurredAt = LocalDateTime.now();
		}
	}

	public Long getId() {
		return id;
	}

	/** The animal this entry is about, or null if it is about an application. */
	public Animal getAnimal() {
		return animal;
	}

	/** The application this entry is about, or null if it is about an animal. */
	public AdoptionApplication getApplication() {
		return application;
	}

	public String getPreviousStatus() {
		return previousStatus;
	}

	public String getNewStatus() {
		return newStatus;
	}

	public UserAccount getActor() {
		return actor;
	}

	public LocalDateTime getOccurredAt() {
		return occurredAt;
	}

	public String getReason() {
		return reason;
	}

}
