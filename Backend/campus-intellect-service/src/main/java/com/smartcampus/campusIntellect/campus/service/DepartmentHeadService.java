package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadCandidateResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadResponse;

import java.util.List;

/**
 * Who heads a department.
 *
 * <p>An appointment, not a field. Somebody is appointed on a date, holds the post, and is
 * relieved of it on another date; a product that only stores the current answer cannot say who
 * signed something last year, and cannot tell "nobody has been appointed" from "nobody filled
 * the form in".
 *
 * <p>Separate from {@code DepartmentService} because the rules are about people rather than
 * about departments: a head must be an active, permanent, teaching member of that same
 * department, and each of those is a reason a request can be refused.
 */
public interface DepartmentHeadService {

    /**
     * Who holds the post now.
     *
     * @param departmentPublicId the department
     * @return the holder, or an answer saying the post is vacant
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    DepartmentHeadResponse current(String departmentPublicId);

    /**
     * The staff who may be appointed to it.
     *
     * <p>The rule made visible: active, permanent, teaching, and of this department. A screen
     * that offered everybody and refused on save would teach administrators to guess.
     *
     * @param departmentPublicId the department
     * @return the eligible staff, which may be empty
     */
    List<DepartmentHeadCandidateResponse> candidates(String departmentPublicId);

    /**
     * Appoints somebody to the post.
     *
     * <p>One transaction: the outgoing head's appointment is closed the day before the new one
     * starts, the incoming head's is opened, and the department's own column is brought in
     * line. Appointing the person who already holds the post is refused rather than written
     * twice - it would read as a change of head on the same day.
     *
     * @param departmentPublicId the department
     * @param request            who, and from when
     * @return the post as it now stands
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if the member of staff does not exist here, or may not hold the post
     */
    DepartmentHeadResponse appoint(String departmentPublicId, DepartmentHeadRequest request);

    /**
     * Leaves the post vacant.
     *
     * <p>The outgoing appointment is closed today and nothing is opened. A department with no
     * head is an ordinary state - somebody has retired, the next appointment is in a week - and
     * the screens say so rather than showing the last holder for ever.
     *
     * @param departmentPublicId the department
     * @return the post, now vacant
     */
    DepartmentHeadResponse vacate(String departmentPublicId);
}
