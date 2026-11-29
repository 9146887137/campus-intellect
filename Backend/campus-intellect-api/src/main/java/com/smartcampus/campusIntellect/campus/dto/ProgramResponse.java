package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.AcademicPattern;
import com.smartcampus.campusIntellect.campus.model.ProgramLevel;
import com.smartcampus.campusIntellect.campus.model.ProgramStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** One programme of study, as a list or a profile needs it. */
@Getter
@Setter
public class ProgramResponse {

    private String publicId;
    private String departmentPublicId;
    private String departmentName;
    private String code;
    private String name;
    private ProgramLevel level;
    private AcademicPattern academicPattern;
    private BigDecimal durationYears;
    private Integer termsPerYear;
    private Integer totalCredits;
    private Integer intakeCapacity;
    private ProgramStatus status;
}
