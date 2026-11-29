package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.BatchStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** One intake group, as a screen shows it. */
@Getter
@Setter
public class BatchResponse {

    private String publicId;
    private String code;
    private String name;

    private String programPublicId;
    private String programName;

    /** The department behind the programme, so a list need not join twice. */
    private String departmentPublicId;
    private String departmentName;

    /** The academic year they were admitted in. */
    private String admissionYearName;

    private Integer intakeCapacity;
    private Integer expectedGraduationYear;
    private BatchStatus status;

    /**
     * How many students are in it.
     *
     * <p>Counted from the students, never stored: a figure kept on the batch would be right
     * until the first transfer and quietly wrong afterwards.
     */
    private long students;

    /** How many places are left, which is what an admissions clerk is actually asking. */
    private long placesLeft;

    private Long rowVersion;
    private Long creator;
    private String creatorName;
    private LocalDateTime createdTime;
    private Long lastModifier;
    private String lastModifierName;
    private LocalDateTime modifiedTime;
}
