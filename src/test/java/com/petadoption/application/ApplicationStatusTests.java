package com.petadoption.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every pair of statuses, checked against docs/models/application-state.puml (PET-22). A pair that is
 * not listed in ALLOWED is forbidden, including a change to the same status.
 */
class ApplicationStatusTests {

	private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED = Map.of(
			ApplicationStatus.SUBMITTED,
			Set.of(ApplicationStatus.IN_REVIEW, ApplicationStatus.WITHDRAWN, ApplicationStatus.CLOSED),
			ApplicationStatus.IN_REVIEW,
			Set.of(ApplicationStatus.APPROVED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN,
					ApplicationStatus.CLOSED),
			ApplicationStatus.APPROVED, Set.of(ApplicationStatus.FINALIZED, ApplicationStatus.CLOSED),
			ApplicationStatus.REJECTED, Set.of(),
			ApplicationStatus.WITHDRAWN, Set.of(),
			ApplicationStatus.CLOSED, Set.of(),
			ApplicationStatus.FINALIZED, Set.of());

	@Test
	void everyStatusIsCovered() {
		assertThat(ALLOWED.keySet()).containsExactlyInAnyOrder(ApplicationStatus.values());
	}

	@ParameterizedTest(name = "{0} to {1}")
	@MethodSource("allowedTransitions")
	void allowedTransitionChangesTheStatusAndReason(ApplicationStatus from, ApplicationStatus to) {
		AdoptionApplication application = TestApplications.inStatus(from);

		application.changeStatus(to, "New reason");

		assertThat(application.getStatus()).isEqualTo(to);
		assertThat(application.getStatusReason()).isEqualTo("New reason");
	}

	@ParameterizedTest(name = "{0} to {1}")
	@MethodSource("forbiddenTransitions")
	void forbiddenTransitionIsRejectedAndChangesNothing(ApplicationStatus from, ApplicationStatus to) {
		AdoptionApplication application = TestApplications.inStatus(from);
		String reasonBefore = application.getStatusReason();

		assertThatThrownBy(() -> application.changeStatus(to, "New reason"))
			.isInstanceOf(InvalidApplicationStatusTransitionException.class)
			.hasMessageContaining(from.name())
			.hasMessageContaining(to.name());

		assertThat(application.getStatus()).isEqualTo(from);
		assertThat(application.getStatusReason()).isEqualTo(reasonBefore);
	}

	@Test
	void submittedInReviewAndApprovedAreOpen() {
		Set<ApplicationStatus> open = EnumSet.noneOf(ApplicationStatus.class);
		for (ApplicationStatus status : ApplicationStatus.values()) {
			if (status.isOpen()) {
				open.add(status);
			}
		}

		assertThat(open).containsExactlyInAnyOrder(
				ApplicationStatus.SUBMITTED, ApplicationStatus.IN_REVIEW, ApplicationStatus.APPROVED);
	}

	@Test
	void onlyOpenStatusesHaveTransitions() {
		for (ApplicationStatus status : ApplicationStatus.values()) {
			assertThat(status.isOpen()).as(status.name()).isEqualTo(!ALLOWED.get(status).isEmpty());
		}
	}

	@Test
	void newApplicationIsSubmittedWithoutReason() {
		AdoptionApplication application = TestApplications.inStatus(ApplicationStatus.SUBMITTED);

		assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
		assertThat(application.getStatusReason()).isNull();
	}

	static Stream<Arguments> allowedTransitions() {
		return allPairs().filter(ApplicationStatusTests::isAllowed).map(pair -> Arguments.of(pair.toArray()));
	}

	static Stream<Arguments> forbiddenTransitions() {
		return allPairs().filter(pair -> !isAllowed(pair)).map(pair -> Arguments.of(pair.toArray()));
	}

	private static boolean isAllowed(List<ApplicationStatus> pair) {
		return ALLOWED.get(pair.get(0)).contains(pair.get(1));
	}

	private static Stream<List<ApplicationStatus>> allPairs() {
		return Arrays.stream(ApplicationStatus.values())
			.flatMap(from -> Arrays.stream(ApplicationStatus.values()).map(to -> List.of(from, to)));
	}

}
