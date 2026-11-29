package com.smartcampus.campusIntellect.campus.model;

/**
 * Where a member of staff stands with the institution.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error here
 * rather than a constraint violation at insert time.
 */
public enum StaffStatus {

    ACTIVE,

    ON_LEAVE,

    SUSPENDED,

    RESIGNED,

    RETIRED,

    TERMINATED
}
