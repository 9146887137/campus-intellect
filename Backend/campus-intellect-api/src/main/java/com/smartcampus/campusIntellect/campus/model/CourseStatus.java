package com.smartcampus.campusIntellect.campus.model;

/**
 * Whether a course is still taught.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error here
 * rather than a constraint violation at insert time.
 */
public enum CourseStatus {

    ACTIVE,

    INACTIVE,

    ARCHIVED
}
