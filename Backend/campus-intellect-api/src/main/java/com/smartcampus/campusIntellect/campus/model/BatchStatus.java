package com.smartcampus.campusIntellect.campus.model;

/** Where an intake group is in its own life. */
public enum BatchStatus {

    /** Taking students, or studying. */
    ACTIVE,

    /** Finished the programme. Kept, because their records point at it. */
    COMPLETED,

    /** Never ran. */
    CANCELLED
}
