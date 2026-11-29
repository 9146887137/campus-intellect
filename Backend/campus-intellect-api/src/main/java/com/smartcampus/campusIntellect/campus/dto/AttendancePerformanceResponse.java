package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * How attendance has gone in a department, month by month.
 *
 * <p>Counted over the marks actually taken in the department's own course offerings, not over
 * the summary table: the summary is per term and says nothing about the shape of a term, and a
 * trend is the point of this.
 */
@Getter
@Setter
public class AttendancePerformanceResponse {

    /** The months covered, oldest first. */
    private List<MonthlyAttendance> months;

    /** Present or late as a percentage of all marks across the whole period, or null for none. */
    private Double overallRate;

    /** Students the summary table has marked as below the attendance threshold. */
    private long studentsBelowThreshold;

    /** Students with an attendance summary at all, so the figure above has a denominator. */
    private long studentsTracked;

    /** One month of marks. */
    @Getter
    @Setter
    public static class MonthlyAttendance {

        /** The month, as {@code 2026-03}, so a caller can sort or format it as it likes. */
        private String month;

        /** Marks taken: one per student per session. */
        private long marks;

        /** Of those, present or late. */
        private long present;

        /** Present as a percentage of marks, or null when no marks were taken that month. */
        private Double rate;
    }
}
