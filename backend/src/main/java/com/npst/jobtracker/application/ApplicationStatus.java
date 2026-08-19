package com.npst.jobtracker.application;

/**
 * The stages an application can occupy.
 *
 * <p>Persisted as a string via {@code @Enumerated(EnumType.STRING)} so the stored
 * value stays readable and reordering the constants cannot corrupt existing rows.
 */
public enum ApplicationStatus {

    /** Starting stage for every newly created application. */
    APPLIED,

    INTERVIEW,

    OFFER,

    REJECTED
}
