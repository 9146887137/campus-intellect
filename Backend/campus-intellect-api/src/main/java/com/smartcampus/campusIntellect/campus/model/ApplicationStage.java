package com.smartcampus.campusIntellect.campus.model;

/**
 * How far an application has got.
 *
 * <p>The order below is the order of the process, and the service moves an application one step
 * at a time. A stage is not a label somebody picks: each is reached by doing the thing before
 * it, which is what makes the funnel on the dashboard a count of what happened rather than of
 * what was typed.
 */
public enum ApplicationStage {

    /** Somebody asked. Nothing has been filled in. */
    ENQUIRY,

    /** The form is open and partly filled. */
    FORM_STARTED,

    /** The applicant has submitted it. */
    SUBMITTED,

    /** Submitted, but something is missing. */
    DOCUMENTS_PENDING,

    /** The institution is checking what was sent. */
    UNDER_VERIFICATION,

    /** An interview has been arranged. */
    INTERVIEW_SCHEDULED,

    /** Verified and ranked, waiting on the decision. */
    MERIT_LIST,

    /** Selected, and an offer has gone out. */
    OFFER_ISSUED,

    /** The applicant has accepted the offer. */
    OFFER_ACCEPTED,

    /** Accepted, waiting on the first payment. */
    FEE_PENDING,

    /** Enrolled. A student record exists, and this application made it. */
    ENROLLED,

    /** Finished without an enrolment: rejected, withdrawn or expired. */
    CLOSED
}
