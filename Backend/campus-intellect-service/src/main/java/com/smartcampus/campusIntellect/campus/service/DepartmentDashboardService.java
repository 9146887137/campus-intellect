package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.DepartmentDashboardResponse;

/**
 * The figures shown at the top of a department's page.
 *
 * <p>Not an {@code IBaseService}: it owns no table. It asks the services that own the staff,
 * programmes, courses and students for their counts and puts them together, which is also why it
 * injects services rather than repositories.
 */
public interface DepartmentDashboardService {

    /**
     * The figures for one department of the caller's institute.
     *
     * @param departmentPublicId the department the figures are about
     * @return the figures, with the department they describe
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    DepartmentDashboardResponse forDepartment(String departmentPublicId);
}
