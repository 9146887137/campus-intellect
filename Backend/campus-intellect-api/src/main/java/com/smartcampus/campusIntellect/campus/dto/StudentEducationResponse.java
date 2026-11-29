package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.EducationLevel;
import com.smartcampus.campusIntellect.campus.model.RecordVerification;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** One qualification a student held before this institution. */
@Getter
@Setter
public class StudentEducationResponse {

    private EducationLevel educationLevel;
    private String boardOrUniversity;
    private String institutionName;
    private String stream;
    private String rollNumber;
    private Integer passingYear;
    private BigDecimal marksObtained;
    private BigDecimal marksTotal;

    /** Worked out by the database from the marks, so the two cannot disagree. */
    private BigDecimal percentage;

    private BigDecimal cgpa;
    private String certificateNumber;
    private RecordVerification verificationStatus;
    private String remarks;
}
