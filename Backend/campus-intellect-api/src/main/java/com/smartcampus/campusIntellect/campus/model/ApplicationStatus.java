package com.smartcampus.campusIntellect.campus.model;

/**
 * Whether an application is still live.
 *
 * <p>Beside {@link ApplicationStage}, which says how far it got. The two answer different
 * questions: a rejected application is CLOSED at REJECTED, and an enrolled one is ENROLLED at
 * COMPLETED, and a list of "applications still being worked on" needs the second.
 */
public enum ApplicationStatus {

    /** Live, somewhere in the process. */
    IN_PROGRESS,

    /** Finished with an enrolment. */
    COMPLETED,

    /** The institution said no. */
    REJECTED,

    /** The applicant pulled out. */
    WITHDRAWN,

    /** Nobody acted in time. */
    EXPIRED,

    /** Paused, usually pending something outside the institution. */
    ON_HOLD
}
