package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * How one member of staff's teaching is going, in figures.
 *
 * <p>Four questions a head of department actually asks, each answered from the records rather
 * than from an opinion: what their students think of them, when they are in front of a class,
 * what they teach, and how those classes did.
 *
 * <p>Every part can be empty, and empty is said rather than filled in. A teacher with no
 * feedback is not a teacher with a score of zero.
 */
@Getter
@Setter
public class StaffPerformanceResponse {

    private String staffPublicId;

    /** What students said, or an empty summary when none of them has. */
    private Rating rating;

    /** Hours in front of a class, by day of the week, Monday first. */
    private List<WeeklyLoad> weeklyLoad;

    /** What they teach, by course. */
    private List<SubjectLoad> subjects;

    /** How their courses did, by course. */
    private List<CourseOutcome> outcomes;

    /** Classes they were due to take, and what happened. */
    private SessionSummary sessions;

    /**
     * What students said.
     *
     * @see StaffFeedbackRequest for what they were asked
     */
    @Getter
    @Setter
    public static class Rating {

        /** How many students have given feedback. Zero means there is nothing to read below. */
        private long responses;

        /** The average of every criterion, out of five, or null when nobody has answered. */
        private Double overall;

        private Double teaching;
        private Double clarity;
        private Double engagement;
        private Double fairness;
        private Double availability;

        /** How many gave each whole-star overall score, one entry per star from 1 to 5. */
        private List<StarCount> distribution;
    }

    /** How many responses sat at one star rating. */
    @Getter
    @Setter
    public static class StarCount {
        private int stars;
        private long responses;
    }

    /** One day of the teaching week. */
    @Getter
    @Setter
    public static class WeeklyLoad {

        /** MONDAY, TUESDAY and so on, as the timetable records it. */
        private String day;

        /** Periods scheduled that day. */
        private long periods;

        /** Those periods as hours, using the institution's own period length. */
        private double hours;
    }

    /** One course they teach, and how much of their week it is. */
    @Getter
    @Setter
    public static class SubjectLoad {
        private String courseCode;
        private String courseTitle;
        private long offerings;
        private double hoursPerWeek;

        /** How many students are registered on those offerings. */
        private long students;
    }

    /** How one of their courses did. */
    @Getter
    @Setter
    public static class CourseOutcome {
        private String courseCode;
        private String courseTitle;

        /** Marks counted. Zero means the course has no published results yet. */
        private long results;

        /** Share of those marks that were a pass, as a percentage. */
        private Double passPercentage;

        /** Average mark as a percentage. */
        private Double averagePercentage;
    }

    /** Classes taken, as the attendance register records them. */
    @Getter
    @Setter
    public static class SessionSummary {

        /** Sessions this person took. */
        private long sessionsTaken;

        /** Students expected across those sessions. */
        private long expected;

        /** Students present across those sessions. */
        private long present;

        /** Present as a share of expected, or null when no session has been taken. */
        private Double attendancePercentage;
    }
}
