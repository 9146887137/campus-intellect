package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.EnrolmentRequest;
import com.smartcampus.campusIntellect.campus.dto.StudentResponse;

/**
 * The one way a student comes into being.
 *
 * <p>There is no "create student" anywhere in this product, and there will not be one. A
 * student exists because an applicant was offered a place and took it; a record typed straight
 * in would have no application behind it, no decision, no offer and no date - and every count
 * of how an intake went would be wrong by one.
 *
 * <p>One call does the whole thing, in one transaction: the student, their first term, the
 * first line of their status history, the person in campus-core, the seat taken in the intake
 * and the application marked enrolled. Half of that is not a student.
 */
public interface EnrolmentService {

    /**
     * Turns an accepted offer into a student.
     *
     * <p>Refused unless the application's offer has been accepted, and refused twice over for
     * an application that has already been enrolled - the database holds the second line.
     *
     * @param applicationPublicId the application to enrol
     * @param request             how they are coming in, and whether they need a bed or a bus
     * @return the student as stored
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if there is no accepted offer, or the application is already enrolled
     */
    StudentResponse enrol(String applicationPublicId, EnrolmentRequest request);
}
