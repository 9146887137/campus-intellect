package com.smartcampus.campusIntellect.campus.model;

/**
 * Where an institution stands.
 *
 * <p>Mirrors the {@code STATUS} enum on the INSTITUTION table. Kept as a Java enum rather than a
 * string so a typo is a compile error instead of a row the database rejects.
 */
public enum InstitutionStatus {

    /** Running; the only one a caller may file new records against. */
    ACTIVE,

    /** Dormant - kept for its history, not accepting new records. */
    INACTIVE,

    /** Barred by the board or the affiliating body. */
    SUSPENDED,

    /** Shut down for good. */
    CLOSED
}
