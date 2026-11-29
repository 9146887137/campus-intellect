package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * How a department's students have done in published results.
 *
 * <p>Counted over {@code COURSE_RESULT} for the courses the department owns, and only over
 * results that have been published: an unpublished mark is a draft, and a pass rate that moves
 * while marks are still being entered is worse than no pass rate at all.
 */
@Getter
@Setter
public class ExamPerformanceResponse {

    /** Published results counted. Zero means nothing has been published yet. */
    private long resultsPublished;

    private long passed;

    private long failed;

    /** Passed as a percentage of those passed or failed, or null when there are none. */
    private Double passRate;

    /** Mean mark across the published results, or null when there are none. */
    private Double averagePercentage;

    /** How many results fall in each grade, highest count first. */
    private List<GradeCount> grades;

    /**
     * The department's courses, weakest pass rate first.
     *
     * <p>Ordered that way on purpose: the point of this list is to show where attention is
     * needed, not to rank the successes.
     */
    private List<CoursePerformance> courses;

    /** How many results carry one grade. */
    @Getter
    @Setter
    public static class GradeCount {
        private String gradeCode;
        private long count;
    }

    /** One course's share of the department's results. */
    @Getter
    @Setter
    public static class CoursePerformance {
        private String courseCode;
        private String courseTitle;
        private long results;
        private long passed;
        private Double passRate;
        private Double averagePercentage;
    }
}
