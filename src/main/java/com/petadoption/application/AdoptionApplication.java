package com.petadoption.application;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import com.petadoption.animal.Animal;
import com.petadoption.security.UserAccount;

/**
 * An applicant's request to adopt one animal (FR-03 to FR-07). Called AdoptionApplication so it is not
 * confused with the Spring Boot application class. Mapped to the adoption_application table from
 * V5__create_adoption_application_table.sql; Hibernate only validates the mapping.
 */
@Entity
@Table(name = "adoption_application")
public class AdoptionApplication {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "animal_id", nullable = false, updatable = false)
	private Animal animal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "applicant_id", nullable = false, updatable = false)
	private UserAccount applicant;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ApplicationStatus status = ApplicationStatus.SUBMITTED;

	@Column(name = "status_reason", length = 500)
	private String statusReason;

	@Column(name = "submitted_at", nullable = false, updatable = false)
	private LocalDateTime submittedAt;

	protected AdoptionApplication() {
		// For JPA.
	}

	/** A new application starts as Submitted. Whether the animal can take applications is checked in PET-36. */
	public AdoptionApplication(Animal animal, UserAccount applicant) {
		this.animal = animal;
		this.applicant = applicant;
	}

	@PrePersist
	void onCreate() {
		if (submittedAt == null) {
			submittedAt = LocalDateTime.now();
		}
	}

	public Long getId() {
		return id;
	}

	public Animal getAnimal() {
		return animal;
	}

	public UserAccount getApplicant() {
		return applicant;
	}

	public ApplicationStatus getStatus() {
		return status;
	}

	/** Why the application has its current status. Null while it is still Submitted. */
	public String getStatusReason() {
		return statusReason;
	}

	/**
	 * Changes the status and records why. This is the only way to change it, so the state model
	 * always applies. A forbidden change throws and leaves the application as it was.
	 */
	public void changeStatus(ApplicationStatus newStatus, String reason) {
		if (!status.canChangeTo(newStatus)) {
			throw new InvalidApplicationStatusTransitionException(status, newStatus);
		}
		this.status = newStatus;
		this.statusReason = reason;
	}

	public LocalDateTime getSubmittedAt() {
		return submittedAt;
	}

}
