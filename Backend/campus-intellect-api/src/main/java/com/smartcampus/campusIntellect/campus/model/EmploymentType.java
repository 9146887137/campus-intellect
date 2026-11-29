package com.smartcampus.campusIntellect.campus.model;

/**
 * The terms a member of staff is employed on.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error here
 * rather than a constraint violation at insert time.
 */
public enum EmploymentType {

    PERMANENT,

    CONTRACT,

    VISITING,

    GUEST,

    PROBATION,

    INTERN
}
