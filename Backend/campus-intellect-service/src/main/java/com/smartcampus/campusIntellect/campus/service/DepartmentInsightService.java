package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.DepartmentInsightResponse;

/**
 * What a department's own figures say about it.
 *
 * <p>Separate from {@link DepartmentDashboardService} because the two answer different questions:
 * that one says what the numbers are, this one says which of them is worth a second look. A
 * screen can show the figures without the findings, and the rules can change without touching
 * how the figures are counted.
 */
public interface DepartmentInsightService {

    /**
     * The findings for one department of the caller's institute.
     *
     * @param departmentPublicId the department to look at
     * @return the findings, most serious first; empty when nothing stands out
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    DepartmentInsightResponse forDepartment(String departmentPublicId);
}
