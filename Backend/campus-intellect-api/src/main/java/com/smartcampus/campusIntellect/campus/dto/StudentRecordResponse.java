package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Everything the institution has recorded about one student's studies.
 *
 * <p>One answer rather than seven, because the page asks all of it at once: the tiles need the
 * totals, the tabs need the rows behind them, and seven round trips to draw one screen is seven
 * chances for the figures to disagree about when they were taken.
 *
 * <p>Nothing here is stored as a total. Attendance is the register as it stands, performance is
 * the marks recorded against the courses they registered on, and the grade point average is
 * computed from the published results at the moment it is read - so no figure can quietly go
 * stale, and a student with nothing recorded comes back empty rather than as a row of zeros
 * that reads like a failing one.
 */
@Getter
@Setter
public class StudentRecordResponse {

    private String studentPublicId;

    /** The totals the tiles show. Present even when every list below is empty. */
    private Summary summary;

    /** Each term they have been enrolled for, most recent first. */
    private List<Term> terms;

    /** Each course they registered on, with its attendance and its result. */
    private List<CourseRow> courses;

    /** Each mark recorded against them in an examination, most recent first. */
    private List<ExamRow> exams;

    /** Attendance by calendar month, oldest first, for the trend. */
    private List<MonthPoint> attendanceByMonth;

    /** Assignments set on their courses, with their own submission where there is one. */
    private List<AssignmentRow> assignments;

    /** Tasks assigned to them, open ones first. */
    private List<TaskRow> tasks;

    /**
     * The figures that answer "how is this student doing?".
     *
     * <p>Every average is null rather than zero where nothing has been recorded. A student
     * whose course has not been examined yet has no performance figure; they do not have a
     * performance figure of nought.
     */
    @Getter
    @Setter
    public static class Summary {

        /** Classes the register expected them at. */
        private long classesHeld;

        /** Those they were present or late for. */
        private long classesAttended;

        /** Attendance as a percentage, or null when no class has been registered. */
        private Double attendancePercentage;

        /** Average mark as a percentage, or null when nothing has been marked. */
        private Double performancePercentage;

        /** How many published results that average is over. */
        private long resultsCounted;

        /** Results that were a pass. */
        private long coursesPassed;

        /** Results that were not. */
        private long coursesFailed;

        /** Credit-weighted average of the grade points awarded, or null when none were. */
        private Double gradePointAverage;

        private double creditsRegistered;
        private double creditsEarned;

        /** Backlogs as the most recent term enrolment records them. */
        private long backlogCount;

        /** Courses they are registered on and have not dropped. */
        private long coursesRegistered;

        /** Assignments published on their courses that they have not submitted. */
        private long assignmentsPending;

        /** Assignments of theirs that have been marked. */
        private long assignmentsGraded;

        /** Tasks assigned to them that are not finished or cancelled. */
        private long tasksOpen;

        /** Tasks assigned to them that are finished. */
        private long tasksDone;
    }

    /** One term they were enrolled for. */
    @Getter
    @Setter
    public static class Term {
        private String termCode;
        private String termName;
        private Integer yearOfStudy;

        /** ENROLLED, COMPLETED and so on, as the enrolment records it. */
        private String status;

        private Double creditsRegistered;
        private Double creditsEarned;

        /** The term's own grade point average, where results have been published. */
        private Double sgpa;

        /** The running average to the end of that term. */
        private Double cgpa;

        private Double attendancePercentage;
        private Long backlogCount;
        private String promotionStatus;
        private String rollNumber;
    }

    /** One course they registered on. */
    @Getter
    @Setter
    public static class CourseRow {
        private String courseCode;
        private String courseTitle;
        private String termName;
        private Double credits;

        /** REGISTERED, DROPPED and so on. */
        private String registrationStatus;

        private long classesHeld;
        private long classesAttended;
        private Double attendancePercentage;

        /** The published result, where there is one. */
        private Double percentage;
        private String gradeCode;
        private Double gradePoint;
        private String resultStatus;
        private Double totalMarks;
        private Double totalMax;
    }

    /** One mark recorded in an examination. */
    @Getter
    @Setter
    public static class ExamRow {
        private String examName;
        private String examCategory;
        private String courseCode;
        private String courseTitle;
        private Double maxMarks;
        private Double marksObtained;
        private Double percentage;
        private String gradeCode;

        /** Null where nobody has decided, rather than false. */
        private Boolean passed;

        private LocalDateTime evaluatedAt;
    }

    /** One calendar month of the attendance register. */
    @Getter
    @Setter
    public static class MonthPoint {

        /** The month as {@code yyyy-MM}, which is what a chart axis is built from. */
        private String month;

        private long held;
        private long attended;
        private Double percentage;
    }

    /** One assignment set on a course they registered on. */
    @Getter
    @Setter
    public static class AssignmentRow {
        private String title;
        private String assignmentType;
        private String courseCode;
        private String courseTitle;
        private Double maxMarks;
        private LocalDateTime dueAt;

        /** Where the assignment itself stands: PUBLISHED, CLOSED, GRADED. */
        private String assignmentStatus;

        /** Where their own submission stands, or null when they have not submitted. */
        private String submissionStatus;

        private LocalDateTime submittedAt;
        private Boolean late;
        private Double marksObtained;
        private String feedback;
    }

    /** One task assigned to them. */
    @Getter
    @Setter
    public static class TaskRow {
        private String title;
        private String taskType;
        private String priority;
        private String status;
        private Integer progressPercent;
        private LocalDateTime dueAt;
        private LocalDateTime completedAt;

        /** OWNER, COLLABORATOR or REVIEWER. */
        private String assigneeRole;
    }
}
