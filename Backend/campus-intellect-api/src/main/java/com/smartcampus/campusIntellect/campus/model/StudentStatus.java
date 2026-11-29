package com.smartcampus.campusIntellect.campus.model;

/**
 * Where a student stands with the institution.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error here
 * rather than a constraint violation at insert time.
 */
public enum StudentStatus {

    PROVISIONAL,

    ACTIVE,

    ON_HOLD,

    DETAINED,

    SUSPENDED,

    GRADUATED,

    TRANSFERRED,

    DROPPED_OUT,

    CANCELLED
}
