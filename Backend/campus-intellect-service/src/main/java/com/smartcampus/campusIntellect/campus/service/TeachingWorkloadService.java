package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.TeachingWorkloadResponse;

/**
 * What a department's teachers are carrying.
 *
 * <p>Its own service rather than part of the dashboard: the dashboard counts things, this one
 * judges them against what each person is contracted for, and the thresholds behind that
 * judgement belong somewhere a head of department can change them.
 */
public interface TeachingWorkloadService {

    /**
     * Every active teacher of the department, heaviest load first.
     *
     * @param departmentPublicId the department
     * @return the teachers and the totals across them
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    TeachingWorkloadResponse forDepartment(String departmentPublicId);
}
