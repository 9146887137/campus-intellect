package com.smartcampus.campusIntellect.campus.mapper;

import com.smartcampus.campusIntellect.campus.dto.CourseResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRef;
import com.smartcampus.campusIntellect.campus.model.Course;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Turns {@link Course} rows into responses. */
@Component("campusCourseMapper")
public class CourseMapper {

    /**
     * One course as the API returns it.
     *
     * @param course     the row
     * @param department the department that owns it, or null when it was not loaded
     * @return the response
     */
    public CourseResponse toResponse(Course course, DepartmentRef department) {
        CourseResponse response = new CourseResponse();
        response.setPublicId(course.getPublicId());
        response.setDepartmentPublicId(department == null ? null : department.publicId());
        response.setDepartmentName(department == null ? null : department.name());
        response.setCode(course.getCode());
        response.setTitle(course.getTitle());
        response.setShortTitle(course.getShortTitle());
        response.setCourseType(course.getCourseType());
        response.setCredits(course.getCredits());
        response.setTheoryHours(course.getTheoryHours());
        response.setPracticalHours(course.getPracticalHours());
        response.setStatus(course.getStatus());
        return response;
    }

    /**
     * A page of courses, in the order given.
     *
     * @param courses     the rows
     * @param departments the departments on the page, keyed by database id
     * @return the responses, in the same order
     */
    public List<CourseResponse> toResponses(List<Course> courses, Map<Long, DepartmentRef> departments) {
        List<CourseResponse> responses = new ArrayList<>(courses.size());
        for (Course course : courses) {
            responses.add(toResponse(course, departments.get(course.getDepartmentId())));
        }
        return responses;
    }
}
