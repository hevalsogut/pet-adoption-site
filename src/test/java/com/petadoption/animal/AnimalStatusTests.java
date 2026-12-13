package com.petadoption.animal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every pair of statuses, checked against docs/models/animal-state.puml (FR-02). A pair that is not
 * listed in ALLOWED is forbidden, including a change to the same status.
 */
class AnimalStatusTests {

	private static final Map<AnimalStatus, Set<AnimalStatus>> ALLOWED = Map.of(
			AnimalStatus.AVAILABLE, Set.of(AnimalStatus.ON_HOLD, AnimalStatus.UNAVAILABLE),
			AnimalStatus.ON_HOLD, Set.of(AnimalStatus.ADOPTED),
			AnimalStatus.UNAVAILABLE, Set.of(AnimalStatus.AVAILABLE),
			AnimalStatus.ADOPTED, Set.of());

	@ParameterizedTest(name = "{0} to {1}")
	@MethodSource("allowedTransitions")
	void allowedTransitionChangesTheStatusAndReason(AnimalStatus from, AnimalStatus to) {
		Animal animal = TestAnimals.inStatus("Luna", from);

		animal.changeStatus(to, "New reason");

		assertThat(animal.getStatus()).isEqualTo(to);
		assertThat(animal.getStatusReason()).isEqualTo("New reason");
	}

	@ParameterizedTest(name = "{0} to {1}")
	@MethodSource("forbiddenTransitions")
	void forbiddenTransitionIsRejectedAndChangesNothing(AnimalStatus from, AnimalStatus to) {
		Animal animal = TestAnimals.inStatus("Luna", from);
		String reasonBefore = animal.getStatusReason();

		assertThatThrownBy(() -> animal.changeStatus(to, "New reason"))
			.isInstanceOf(InvalidAnimalStatusTransitionException.class)
			.hasMessageContaining(from.name())
			.hasMessageContaining(to.name());

		assertThat(animal.getStatus()).isEqualTo(from);
		assertThat(animal.getStatusReason()).isEqualTo(reasonBefore);
	}

	static Stream<Arguments> allowedTransitions() {
		return allPairs().filter(pair -> isAllowed(pair)).map(pair -> Arguments.of(pair.toArray()));
	}

	static Stream<Arguments> forbiddenTransitions() {
		return allPairs().filter(pair -> !isAllowed(pair)).map(pair -> Arguments.of(pair.toArray()));
	}

	private static boolean isAllowed(List<AnimalStatus> pair) {
		return ALLOWED.get(pair.get(0)).contains(pair.get(1));
	}

	private static Stream<List<AnimalStatus>> allPairs() {
		return Arrays.stream(AnimalStatus.values())
			.flatMap(from -> Arrays.stream(AnimalStatus.values()).map(to -> List.of(from, to)));
	}

}
