package com.petadoption.animal;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * An animal offered for adoption (FR-01). Mapped to the pet table created by Flyway;
 * Hibernate only validates the mapping, so a column change needs a new migration.
 */
@Entity
@Table(name = "pet")
public class Animal {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Version
	@Column(nullable = false)
	private Long version;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 50)
	private String species;

	@Column(length = 100)
	private String breed;

	private Integer age;

	@Column(length = 2000)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AnimalStatus status = AnimalStatus.AVAILABLE;

	@Column(name = "status_reason", length = 500)
	private String statusReason;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	protected Animal() {
		// For JPA.
	}

	public Animal(String name, String species, String breed, Integer age, String description) {
		this.name = name;
		this.species = species;
		this.breed = breed;
		this.age = age;
		this.description = description;
	}

	@PrePersist
	void onCreate() {
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getSpecies() {
		return species;
	}

	public void setSpecies(String species) {
		this.species = species;
	}

	public String getBreed() {
		return breed;
	}

	public void setBreed(String breed) {
		this.breed = breed;
	}

	public Integer getAge() {
		return age;
	}

	public void setAge(Integer age) {
		this.age = age;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public AnimalStatus getStatus() {
		return status;
	}

	/** Why the animal has its current status. Null if the status has never changed. */
	public String getStatusReason() {
		return statusReason;
	}

	/**
	 * Changes the status and records why. This is the only way to change it, so the state model
	 * always applies. A forbidden change throws and leaves the animal as it was.
	 */
	public void changeStatus(AnimalStatus newStatus, String reason) {
		if (!status.canChangeTo(newStatus)) {
			throw new InvalidAnimalStatusTransitionException(status, newStatus);
		}
		this.status = newStatus;
		this.statusReason = reason;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

}
