package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * The filters the student list accepts. All optional.
 *
 * <p>{@code departmentPublicId} is answered through the programme: a student has no department of
 * their own, so the service resolves the department's programmes and matches on those.
 */
@Getter
@Setter
public class StudentSearchRequest extends PageableSearchRequest {

    /** Matched against admission, enrolment and roll numbers, case-insensitively. */
    private String search;

    @Size(max = 26, message = "departmentPublicId must be at most 26 characters")
    private String departmentPublicId;

    @Size(max = 26, message = "programPublicId must be at most 26 characters")
    private String programPublicId;

    private StudentStatus status;

    public StudentSearchRequest() {
        setSortBy("admissionNumber");
    }
}
