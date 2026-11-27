package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.enums.TeacherLectureResponseStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LectureTeacherResponseDto {

    @NotNull
    private TeacherLectureResponseStatus responseStatus;

    /** Required when responseStatus is QUERY_RAISED; optional for REJECTED */
    private String queryText;
}
