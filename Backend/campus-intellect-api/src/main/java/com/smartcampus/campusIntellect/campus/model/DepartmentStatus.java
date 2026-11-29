package com.smartcampus.campusIntellect.campus.model;

/**
 * Where a department stands.
 *
 * <p>Mirrors the {@code STATUS} enum on the DEPARTMENT table exactly. A department is never
 * deleted outright - programmes, staff and students reference it, and those references have to
 * keep resolving - so it is retired by moving to {@link #INACTIVE} or folded into another with
 * {@link #MERGED}.
 */
public enum DepartmentStatus {

    /** Running, and accepting programmes, staff and students. */
    ACTIVE,

    /** Retired. Kept so historical references still resolve. */
    INACTIVE,

    /** Folded into another department, which now owns its people and programmes. */
    MERGED
}
