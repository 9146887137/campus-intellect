package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * What the department's teachers are carrying.
 *
 * <p>Scoped by the teacher's own department, not by whose course it is: a lecturer in this
 * department teaching a course another department owns is still this head of department's
 * problem when the hours add up. The load is the person's whole load.
 *
 * <p>Only active teaching staff are counted. Administrative and support staff have no teaching
 * load to be over or under, and including them would drag every average down.
 */
@Getter
@Setter
public class TeachingWorkloadResponse {

    /** The teachers, heaviest load first. */
    private List<TeacherWorkload> teachers;

    /** Active teaching staff in the department. */
    private long teacherCount;

    /** Hours a week assigned across all of them. */
    private double assignedHoursTotal;

    /** Mean of the teachers who have a contracted load, as a percentage. Null when none do. */
    private Double averageUtilisation;

    /** Teachers above the ceiling. */
    private long overloadedCount;

    /** Teachers at or below the floor, contracted load aside. */
    private long underloadedCount;

    /** Teachers with nothing assigned at all. */
    private long unassignedCount;

    /** What one teacher is carrying. */
    @Getter
    @Setter
    public static class TeacherWorkload {

        private String staffPublicId;
        private String employeeCode;
        private String designation;

        /** Current offerings they teach on: planned or running, not finished or cancelled. */
        private long offerings;

        /**
         * Hours a week the assignments add up to.
         *
         * <p>From {@code OFFERING_TEACHER.WEEKLY_HOURS} where it is set, and otherwise from the
         * course's own theory, tutorial and practical hours - an assignment with no hours stated
         * is still teaching, and counting it as zero would hide the load.
         */
        private double assignedHoursPerWeek;

        /** What their record says they should carry, or null when nobody has set one. */
        private Integer contractedHoursPerWeek;

        /** Assigned over contracted, as a percentage. Null when there is no contracted load. */
        private Double utilisation;

        /**
         * Where they sit: {@code OVERLOADED}, {@code BALANCED}, {@code LIGHT},
         * {@code UNASSIGNED}, or {@code NO_CONTRACT} when their contracted load is not recorded
         * and nothing can be judged.
         */
        private String band;
    }
}
