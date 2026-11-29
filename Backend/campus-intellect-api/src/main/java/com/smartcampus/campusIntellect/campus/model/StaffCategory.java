package com.smartcampus.campusIntellect.campus.model;

/**
 * What kind of post a member of staff holds.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error here
 * rather than a constraint violation at insert time.
 */
public enum StaffCategory {

    TEACHING,

    NON_TEACHING,

    ADMINISTRATIVE,

    SUPPORT
}
