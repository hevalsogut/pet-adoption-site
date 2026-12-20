package com.petadoption.application;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.petadoption.security.Role;
import com.petadoption.security.SignedInUser;
import com.petadoption.security.UserAccount;

/** Reads applications for the API (FR-04, PET-38). Changes go through the other application services. */
@Service
@Transactional(readOnly = true)
public class ApplicationQueryService {

	private final AdoptionApplicationRepository applications;

	private final SignedInUser signedInUser;

	public ApplicationQueryService(AdoptionApplicationRepository applications, SignedInUser signedInUser) {
		this.applications = applications;
		this.signedInUser = signedInUser;
	}

	/** The signed-in applicant's own applications, newest first, with status and any closing reason. */
	public List<ApplicationResponse> mine() {
		return applications.findByApplicantIdOrderBySubmittedAtDescIdDesc(signedInUser.account().getId()).stream()
			.map(ApplicationResponse::from)
			.toList();
	}

	/**
	 * One application. Staff and Managers can read any application; an Applicant only their own. Another
	 * applicant's application gets the same 404 as an unknown id, so applicants cannot learn which ids exist.
	 *
	 * @throws ResponseStatusException 404 if the application does not exist or the applicant does not own it
	 */
	public ApplicationResponse get(Long id) {
		UserAccount user = signedInUser.account();
		return applications.findById(id)
			.filter(application -> user.getRole() != Role.APPLICANT
					|| application.getApplicant().getId().equals(user.getId()))
			.map(application -> ApplicationResponse.from(application, user.getRole() != Role.APPLICANT))
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

}
