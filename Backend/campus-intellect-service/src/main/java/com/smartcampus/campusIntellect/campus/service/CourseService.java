package com.smartcampus.campusIntellect.campus.service;

import com.enttribe.core.generic.service.IBaseService;
import com.smartcampus.campusIntellect.campus.dto.CourseResponse;
import com.smartcampus.campusIntellect.campus.dto.CourseSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.model.Course;
import com.smartcampus.campusIntellect.campus.model.CourseStatus;

/**
 * Courses of the institute the caller belongs to.
 *
 * <p>Read-only for now. A course belongs to the department that owns its syllabus, which is what
 * a department's course list and course count are built on.
 */
public interface CourseService extends IBaseService<Long, Course> {

    /**
     * A page of courses matching the filters.
     *
     * @param request the filters, sorting and page; may be null for the defaults
     * @return the page
     */
    PagedResponse<CourseResponse> search(CourseSearchRequest request);

    /**
     * How many match, without fetching them.
     *
     * @param request the filters; paging and sorting are ignored
     * @return the number matching
     */
    long count(CourseSearchRequest request);

    /**
     * One course of this institute.
     *
     * @param publicId the identifier the API exposes
     * @return the course
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live course with that id
     */
    CourseResponse findByPublicId(String publicId);

    /**
     * How many courses a department owns, narrowed by state.
     *
     * @param departmentId the department's database id
     * @param status       only this state, or null for any
     * @return the number of courses
     */
    long countForDepartment(Long departmentId, CourseStatus status);
}
