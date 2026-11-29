package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * The figures at the top of a department's page.
 *
 * <p>One call rather than five counts from the browser: the five numbers are read together, and
 * five round trips would let them disagree with each other while the page draws.
 *
 * <p>Every figure counts only live records of the caller's own institute.
 */
@Getter
@Setter
public class DepartmentDashboardResponse {

    /** The department the figures are about. */
    private DepartmentResponse department;

    /** Staff attached to the department, in any state. */
    private long staffTotal;

    /** Of those, the ones currently working. */
    private long staffActive;

    /** Of those, the ones who teach. */
    private long staffTeaching;

    /** Programmes the department runs. */
    private long programTotal;

    /** Of those, the ones still taking students. */
    private long programActive;

    /** Courses the department owns. */
    private long courseTotal;

    /** Students on the department's programmes, in any state. */
    private long studentTotal;

    /** Of those, the ones currently studying. */
    private long studentActive;

    /**
     * Active students per active teaching member of staff, or null when there are no teachers.
     *
     * <p>Computed here rather than in the browser so every screen that shows it agrees on what it
     * means, and so a department with no teachers shows nothing rather than a division by zero.
     */
    private Double studentsPerTeacher;
}
