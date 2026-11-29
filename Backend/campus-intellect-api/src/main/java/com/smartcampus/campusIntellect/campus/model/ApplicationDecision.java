package com.smartcampus.campusIntellect.campus.model;

/**
 * What the institution decided about an application.
 *
 * <p>Recorded with who decided it and when. An offer may only be issued against a SELECTED
 * decision, which is what stops an offer being the decision.
 */
public enum ApplicationDecision {

    /** Offer them a place. */
    SELECTED,

    /** Keep them for a place that may free up. */
    WAITLISTED,

    /** No place. */
    REJECTED
}
