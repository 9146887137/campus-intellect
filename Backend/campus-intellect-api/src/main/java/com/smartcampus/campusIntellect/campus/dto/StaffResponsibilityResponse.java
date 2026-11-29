package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A post a member of staff holds in a department, beyond simply belonging to it.
 *
 * <p>Head of department, deputy, coordinator, examinations in charge. Held as dated rows, so a
 * profile can say what somebody holds now and what they held before.
 */
@Getter
@Setter
public class StaffResponsibilityResponse {

    private String departmentPublicId;
    private String departmentName;

    /** HOD, DEPUTY_HOD, COORDINATOR, EXAM_INCHARGE or MEMBER. */
    private String roleInDepartment;

    private LocalDate validFrom;

    /** When the post ended, or null while it is held. */
    private LocalDate validTill;
}
