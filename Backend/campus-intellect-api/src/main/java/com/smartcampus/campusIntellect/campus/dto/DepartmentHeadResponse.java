package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Who heads a department, and since when.
 *
 * <p>Read from the appointment rather than from the department row: the department carries the
 * current holder so a list need not join, but the appointment is where the dates live and is
 * what this answers with.
 *
 * <p>A vacant post is an answer, not an error. Every field but {@code vacant} is null then.
 */
@Getter
@Setter
public class DepartmentHeadResponse {

    private String departmentPublicId;

    /** True when nobody holds the post. */
    private boolean vacant;

    private String staffPublicId;
    private String employeeCode;

    /** Their name, from campus-core. Null when core could not be asked. */
    private String fullName;

    private String designation;

    /** The day the appointment took effect. */
    private LocalDate since;

    /** What they were doing before, for the "changed from" line on the screen. */
    private String previousHeadName;
}
