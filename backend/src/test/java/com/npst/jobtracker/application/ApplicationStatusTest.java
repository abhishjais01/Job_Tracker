package com.npst.jobtracker.application;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exhaustive check of the status pipeline.
 *
 * <p>The expected moves are spelled out here rather than read from
 * {@link ApplicationStatus}, so the test genuinely constrains the production map
 * instead of restating it.
 */
class ApplicationStatusTest {

    /** The only moves the pipeline permits: APPLIED -> INTERVIEW -> OFFER/REJECTED. */
    private static final Set<String> LEGAL_MOVES = Set.of(
            "APPLIED->INTERVIEW",
            "INTERVIEW->OFFER",
            "INTERVIEW->REJECTED");

    /** Every ordered pair of stages, including each stage paired with itself. */
    private static Stream<Arguments> allStagePairs() {
        return Arrays.stream(ApplicationStatus.values())
                .flatMap(from -> Arrays.stream(ApplicationStatus.values())
                        .map(to -> Arguments.of(from, to)));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("allStagePairs")
    @DisplayName("every stage pair is allowed only if the pipeline names it")
    void canTransitionToMatchesThePipeline(ApplicationStatus from, ApplicationStatus to) {
        boolean expected = LEGAL_MOVES.contains(from + "->" + to);

        assertThat(from.canTransitionTo(to)).isEqualTo(expected);
    }

    @ParameterizedTest
    @EnumSource(ApplicationStatus.class)
    @DisplayName("no stage can transition to itself")
    void noStageTransitionsToItself(ApplicationStatus stage) {
        assertThat(stage.canTransitionTo(stage)).isFalse();
    }

    @Test
    @DisplayName("only OFFER and REJECTED are final")
    void terminalStagesAreOfferAndRejected() {
        assertThat(ApplicationStatus.APPLIED.isTerminal()).isFalse();
        assertThat(ApplicationStatus.INTERVIEW.isTerminal()).isFalse();
        assertThat(ApplicationStatus.OFFER.isTerminal()).isTrue();
        assertThat(ApplicationStatus.REJECTED.isTerminal()).isTrue();
    }

    @Test
    @DisplayName("nextStates reports exactly the reachable stages")
    void nextStatesAreTheReachableStages() {
        assertThat(ApplicationStatus.APPLIED.nextStates())
                .containsExactly(ApplicationStatus.INTERVIEW);
        assertThat(ApplicationStatus.INTERVIEW.nextStates())
                .containsExactlyInAnyOrder(ApplicationStatus.OFFER, ApplicationStatus.REJECTED);
        assertThat(ApplicationStatus.OFFER.nextStates()).isEmpty();
        assertThat(ApplicationStatus.REJECTED.nextStates()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(ApplicationStatus.class)
    @DisplayName("a stage is final exactly when nothing follows it")
    void terminalIsConsistentWithNextStates(ApplicationStatus stage) {
        assertThat(stage.isTerminal()).isEqualTo(stage.nextStates().isEmpty());
    }

    @Test
    @DisplayName("a rejection is reachable only from INTERVIEW")
    void rejectionRequiresAnInterview() {
        // A deliberate reading of the brief: an application cannot go straight
        // from APPLIED to REJECTED without an interview stage in between.
        assertThat(ApplicationStatus.APPLIED.canTransitionTo(ApplicationStatus.REJECTED)).isFalse();
        assertThat(ApplicationStatus.INTERVIEW.canTransitionTo(ApplicationStatus.REJECTED)).isTrue();
    }
}
