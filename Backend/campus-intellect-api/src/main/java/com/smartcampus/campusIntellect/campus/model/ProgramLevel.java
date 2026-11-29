package com.smartcampus.campusIntellect.campus.model;

/**
 * The level a programme is awarded at.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error here
 * rather than a constraint violation at insert time.
 */
public enum ProgramLevel {

    PRIMARY,

    SECONDARY,

    HIGHER_SECONDARY,

    DIPLOMA,

    UNDERGRADUATE,

    POSTGRADUATE,

    DOCTORATE,

    CERTIFICATE
}
