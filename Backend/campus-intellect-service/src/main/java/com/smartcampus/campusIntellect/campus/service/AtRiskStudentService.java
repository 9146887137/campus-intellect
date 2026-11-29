package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.AtRiskStudentsResponse;

/**
 * Which of a department's students need someone to look at them.
 *
 * <p>Its own service because the rules are its own: what counts as short of attendance, how many
 * failures are a backlog worth chasing, and whether money owed belongs in the same list are
 * decisions an institute makes, and they should not be buried in a dashboard that counts rows.
 */
public interface AtRiskStudentService {

    /**
     * The department's students who trip at least one rule, most at risk first.
     *
     * @param departmentPublicId the department
     * @param limit              how many to return; the summary still counts them all
     * @return the list and the totals behind it
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    AtRiskStudentsResponse forDepartment(String departmentPublicId, int limit);
}
