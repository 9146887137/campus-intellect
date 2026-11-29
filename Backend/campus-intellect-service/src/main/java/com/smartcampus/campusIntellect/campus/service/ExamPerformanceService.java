package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.ExamPerformanceResponse;

/**
 * How a department's students have done in published results.
 *
 * <p>Owns the reads over {@code COURSE_RESULT}. Nothing else in this package touches that table,
 * so what "a pass rate" means is decided in one place.
 */
public interface ExamPerformanceService {

    /**
     * The department's results: totals, grades, and its courses weakest first.
     *
     * @param departmentPublicId the department
     * @return the figures; empty rather than absent when nothing has been published
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    ExamPerformanceResponse forDepartment(String departmentPublicId);
}
