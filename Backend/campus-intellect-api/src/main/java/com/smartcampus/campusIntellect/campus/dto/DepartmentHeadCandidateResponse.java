package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Somebody who may be appointed head of a department.
 *
 * <p>The list is the rule made visible. A screen that offered every member of staff and then
 * refused four of them on save would be teaching administrators to guess; this is the set that
 * will be accepted.
 */
@Getter
@Setter
public class DepartmentHeadCandidateResponse {

    private String staffPublicId;
    private String employeeCode;

    /** Their name, from campus-core. Null when core could not be asked. */
    private String fullName;

    private String designation;

    /** What they hold, so a reader can tell two professors apart. */
    private String highestQualification;
    private String specialization;

    private LocalDate joiningDate;

    /** True when this is the person who holds the post now. */
    private boolean current;
}
