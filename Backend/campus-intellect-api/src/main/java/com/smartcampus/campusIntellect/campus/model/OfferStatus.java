package com.smartcampus.campusIntellect.campus.model;

/**
 * Where an offer stands.
 *
 * <p>Only an ACCEPTED offer can be enrolled, and the database keeps one live offer per
 * application, so an applicant cannot hold two places at once.
 */
public enum OfferStatus {

    /** Sent, awaiting an answer. */
    ISSUED,

    /** The applicant took the place. */
    ACCEPTED,

    /** The applicant turned it down. */
    DECLINED,

    /** Nobody answered before it ran out. */
    EXPIRED,

    /** The institution took it back. */
    WITHDRAWN
}
