package com.smartcampus.campusIntellect.campus.model;

/**
 * Which kind of record an address hangs off.
 *
 * <p>Mirrors the column's own enum, so a value the database would refuse is a compile error
 * here rather than a constraint violation at insert time.
 */
public enum AddressOwnerType {

    STAFF,

    STUDENT
}
