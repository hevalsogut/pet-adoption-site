package com.petadoption.application;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.petadoption.history.StatusHistoryService;

@Service
public class ApplicationReviewService {

	private final AdoptionApplicationRepository applications;

	private final StatusHistoryService history;

	public ApplicationReviewService(AdoptionApplicationRepository applications, StatusHistoryService history) {
		this.applications = applications;
		this.history = history;
	}

	/**
	 * Staff or a Manager starts the review of a Submitted application (FR-05). The change and its
	 * history entry, with the signed-in user as actor, are saved in one transaction.
	 * <p>
	 * The application row stays locked until the transaction ends, so if two people start the same
	 * review at once, the second one finds it In Review and gets 409.
	 *
	 * @throws ResponseStatusException 404 if no application has this id
	 * @throws InvalidApplicationStatusTransitionException if the application is not Submitted
	 */
	@Transactional
	public AdoptionApplication startReview(Long id) {
		AdoptionApplication application = applications.findByIdForUpdate(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		history.changeApplicationStatus(application, ApplicationStatus.IN_REVIEW, null);
		return application;
	}

}
