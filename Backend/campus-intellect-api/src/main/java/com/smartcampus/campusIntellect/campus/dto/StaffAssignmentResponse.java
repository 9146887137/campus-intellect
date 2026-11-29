package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * One course a member of staff is teaching this term.
 *
 * <p>Read from the offering they are attached to, not from anything stored on the staff row:
 * a teaching assignment belongs to the offering, and duplicating it here would let the two
 * disagree about who is in front of the class.
 */
@Getter
@Setter
public class StaffAssignmentResponse {

    /** The offering, by public id, so a caller can open it. */
    private String offeringPublicId;

    private String courseCode;
    private String courseTitle;

    /** The term the offering runs in, by name. */
    private String termName;

    /** The section being taught, where the offering names one. */
    private String sectionName;

    /** PRIMARY, CO_TEACHER, LAB_INSTRUCTOR or GUEST. */
    private String teachingRole;

    /**
     * Hours a week this assignment is worth.
     *
     * <p>The hours recorded on the assignment where there are any, and the course's own
     * contact hours where there are not - which is how the workload figures are reached.
     */
    private Integer weeklyHours;

    /** PLANNED, RUNNING, COMPLETED or CANCELLED. */
    private String offeringStatus;
}
