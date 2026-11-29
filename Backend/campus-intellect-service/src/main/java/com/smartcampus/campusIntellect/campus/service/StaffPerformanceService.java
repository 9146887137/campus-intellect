package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.StaffFeedbackRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse;

/**
 * How one member of staff's teaching is going, and what students said about it.
 *
 * <p>Everything here is derived when it is asked for. Nothing is a stored total, so no figure
 * on a teacher's page can drift from the timetable, the marks or the feedback behind it.
 */
public interface StaffPerformanceService {

    /**
     * The figures behind one teacher's page.
     *
     * @param staffPublicId the identifier the API exposes
     * @return their rating, their week, their subjects, their results and their attendance
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has nobody with that id
     */
    StaffPerformanceResponse forStaff(String staffPublicId);

    /**
     * Records what one student thought of the teaching they received.
     *
     * <p>The student is taken from the signed-in user, never from the payload, so nobody can
     * file feedback as somebody else. One student may rate one teacher on one offering once.
     *
     * @param staffPublicId who is being rated
     * @param request       the offering and the scores
     * @return the teacher's figures as they now stand
     * @throws com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException
     *         if this student has already rated this teaching
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if the offering is not one this teacher teaches, or the caller is not a student
     *         registered on it
     */
    StaffPerformanceResponse recordFeedback(String staffPublicId, StaffFeedbackRequest request);
}
