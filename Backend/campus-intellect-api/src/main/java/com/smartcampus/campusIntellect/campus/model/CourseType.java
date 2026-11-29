package com.smartcampus.campusIntellect.campus.model;

/**
 * What part a course plays in a curriculum.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error here
 * rather than a constraint violation at insert time.
 */
public enum CourseType {

    CORE,

    ELECTIVE,

    OPEN_ELECTIVE,

    LAB,

    PROJECT,

    INTERNSHIP,

    AUDIT,

    VALUE_ADDED
}
