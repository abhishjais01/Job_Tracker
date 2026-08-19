package com.npst.jobtracker.application;

import java.util.Map;
import java.util.Set;

/**
 * The stages an application can occupy, and the only moves allowed between them:
 *
 * <pre>
 *   APPLIED --> INTERVIEW --> OFFER
 *                        \--> REJECTED
 * </pre>
 *
 * <p>The whole rule set is the single map below. Every check goes through it, so
 * there is exactly one place to read — or change — the pipeline.
 *
 * <p>Persisted as a string via {@code @Enumerated(EnumType.STRING)} so the stored
 * value stays readable and reordering the constants cannot corrupt existing rows.
 */
public enum ApplicationStatus {

    /** Starting stage for every newly created application. */
    APPLIED,

    INTERVIEW,

    /** Final stage. */
    OFFER,

    /** Final stage. */
    REJECTED;

    /**
     * Stage -> the stages reachable from it. A stage mapped to an empty set is
     * final: nothing can follow it.
     *
     * <p>Only {@code INTERVIEW} leads to {@code REJECTED}, matching the pipeline
     * as written. Allowing a rejection straight from {@code APPLIED} would be a
     * one-entry change here and nowhere else.
     */
    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED_TRANSITIONS = Map.of(
            APPLIED, Set.of(INTERVIEW),
            INTERVIEW, Set.of(OFFER, REJECTED),
            OFFER, Set.of(),
            REJECTED, Set.of());

    /** The stages this one may move to; empty if this stage is final. */
    public Set<ApplicationStatus> nextStates() {
        return ALLOWED_TRANSITIONS.get(this);
    }

    /**
     * Whether moving to {@code target} is permitted. Moving to the same stage is
     * not, since a stage never appears among its own next states.
     */
    public boolean canTransitionTo(ApplicationStatus target) {
        return nextStates().contains(target);
    }

    /** Whether this is an end stage, from which nothing further is allowed. */
    public boolean isTerminal() {
        return nextStates().isEmpty();
    }
}
