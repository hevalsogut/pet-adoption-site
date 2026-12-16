package com.petadoption.history;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StatusHistoryController {

	private final StatusHistoryReader history;

	public StatusHistoryController(StatusHistoryReader history) {
		this.history = history;
	}

	@GetMapping("/applications/{id}/history")
	@PreAuthorize("hasAnyRole('APPLICANT', 'STAFF', 'MANAGER')")
	public List<StatusHistoryEntry> applicationHistory(@PathVariable("id") Long id) {
		return history.applicationHistory(id);
	}

	@GetMapping("/animals/{id}/history")
	@PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
	public List<StatusHistoryEntry> animalHistory(@PathVariable("id") Long id) {
		return history.animalHistory(id);
	}

}
