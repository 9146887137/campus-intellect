package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.AttendancePerformanceResponse;

/**
 * How attendance has gone in a department, month by month.
 *
 * <p>Owns the reads over the attendance tables, so what "attended" means - present or late, not
 * excused - is decided once.
 */
public interface AttendancePerformanceService {

    /**
     * The department's attendance over the last so many months.
     *
     * @param departmentPublicId the department
     * @param months             how far back to look; clamped to something sensible
     * @return the figures; an empty series rather than absent when no marks were taken
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    AttendancePerformanceResponse forDepartment(String departmentPublicId, int months);
}
