package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.CourseStatus;
import com.smartcampus.campusIntellect.campus.model.CourseType;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** The filters the course list accepts. All optional. */
@Getter
@Setter
public class CourseSearchRequest extends PageableSearchRequest {

    /** Matched against code and title, case-insensitively. */
    private String search;

    @Size(max = 26, message = "departmentPublicId must be at most 26 characters")
    private String departmentPublicId;

    private CourseType courseType;

    private CourseStatus status;

    public CourseSearchRequest() {
        setSortBy("code");
    }
}
