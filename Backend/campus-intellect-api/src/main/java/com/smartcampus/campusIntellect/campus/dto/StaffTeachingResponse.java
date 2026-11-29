package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * What one member of staff is carrying this term.
 *
 * <p>The assignments and the two numbers a reader actually compares: what they are contracted
 * for and what they have been given. Both are derived - nothing here is a stored total - so
 * they cannot drift from the offerings they are counted from.
 */
@Getter
@Setter
public class StaffTeachingResponse {

    private String staffPublicId;

    /** Contracted teaching hours a week, or null where the post has no teaching load. */
    private Integer contractedHoursPerWeek;

    /** Hours a week the current offerings add up to. */
    private double assignedHoursPerWeek;

    /** Assigned hours as a percentage of contracted, or null when there is nothing to compare. */
    private Double utilisationPercentage;

    /** OVERLOADED, BALANCED or LIGHT, by the same thresholds the department view uses. */
    private String band;

    /** The offerings behind the figures, so the reader can check them. */
    private List<StaffAssignmentResponse> assignments;
}
