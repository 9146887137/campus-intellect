package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * The students of a department who need someone to look at them.
 *
 * <p>A named list, not a count. A figure saying forty students are at risk tells a head of
 * department there is a problem; this tells them which forty, and why each one is on the list.
 *
 * <p>The reasons are rules over the records - attendance below the line, published failures
 * still outstanding, fees past their due date - not a prediction. Each student carries the
 * figures behind their own flags, so an adviser can check the list rather than trust it.
 */
@Getter
@Setter
public class AtRiskStudentsResponse {

    /** The students, most at risk first. */
    private List<AtRiskStudent> students;

    /** How many of the department's active students were examined. */
    private long studentsConsidered;

    /** How many came out with at least one flag. */
    private long studentsAtRisk;

    /** Of those, how many for each reason. A student can be counted in more than one. */
    private long flaggedForAttendance;

    private long flaggedForBacklogs;

    private long flaggedForFees;

    /** One student, and what put them on the list. */
    @Getter
    @Setter
    public static class AtRiskStudent {

        private String studentPublicId;
        private String admissionNumber;
        private String rollNumber;
        private String programName;
        private Integer currentYearOfStudy;

        /** Mean attendance across the terms recorded, or null when none is. */
        private Double attendancePercentage;

        /** Published failures not yet cleared. */
        private long backlogs;

        /** Invoices past their due date with something still owing. */
        private long overdueInvoices;

        /** What is owed on them. */
        private BigDecimal overdueAmount;

        /**
         * The reasons, in plain words, each with its figure.
         *
         * <p>What makes the list usable: "flagged" means nothing on its own, and the adviser who
         * has to ring the student needs to know whether it is about money or attendance.
         */
        private List<String> reasons;

        /**
         * How many of the three rules tripped, weighted.
         *
         * <p>Deliberately a small whole number rather than a probability: it is a count of
         * concerns, and dressing it up as 0.78 would suggest a model that does not exist.
         */
        private int riskScore;

        /** {@code HIGH}, {@code MEDIUM} or {@code LOW}, from the score. */
        private String riskBand;
    }
}
