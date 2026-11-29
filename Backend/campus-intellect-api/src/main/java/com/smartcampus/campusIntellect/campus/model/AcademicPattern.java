package com.smartcampus.campusIntellect.campus.model;

/**
 * How a programme's year is divided.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error here
 * rather than a constraint violation at insert time.
 */
public enum AcademicPattern {

    ANNUAL,

    SEMESTER,

    TRIMESTER
}
