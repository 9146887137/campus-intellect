package com.smartcampus.campusIntellect.campus.model;

/**
 * Where a document an applicant produced has got to.
 *
 * <p>Four states, because an admissions office has four answers: nobody has looked at it yet,
 * somebody has and it is good, somebody has and it is not, and somebody has and wants it
 * again. The last two are different: a rejected certificate ends an application, a resubmit
 * asks for a better photograph.
 */
public enum DocumentVerification {
    PENDING,
    VERIFIED,
    REJECTED,
    RESUBMIT
}
