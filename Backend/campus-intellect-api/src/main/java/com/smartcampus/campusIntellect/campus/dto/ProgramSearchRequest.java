package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.ProgramLevel;
import com.smartcampus.campusIntellect.campus.model.ProgramStatus;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** The filters the programme list accepts. All optional. */
@Getter
@Setter
public class ProgramSearchRequest extends PageableSearchRequest {

    /** Matched against code and name, case-insensitively. */
    private String search;

    @Size(max = 26, message = "departmentPublicId must be at most 26 characters")
    private String departmentPublicId;

    private ProgramLevel level;

    private ProgramStatus status;

    public ProgramSearchRequest() {
        setSortBy("name");
    }
}
