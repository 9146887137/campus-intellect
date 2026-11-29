package com.smartcampus.campusIntellect.campus.model;

/**
 * A post somebody holds in a department.
 *
 * <p>The words the database already uses, so a role read from a row and a role written by this
 * service are the same thing. Belonging to a department is {@link #MEMBER}; the rest are posts
 * somebody is appointed to and relieved of, and each one is dated.
 */
public enum DepartmentRole {

    /** Head of department: the academic in charge of it. One at a time. */
    HOD,

    /** Stands in for the head. */
    DEPUTY_HOD,

    /** Runs something within the department - a programme, a laboratory. */
    COORDINATOR,

    /** Responsible for the department's examinations. */
    EXAM_INCHARGE,

    /** Belongs to the department and holds no post in it. */
    MEMBER
}
