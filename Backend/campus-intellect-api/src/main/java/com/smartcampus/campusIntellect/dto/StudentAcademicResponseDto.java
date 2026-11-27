package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import com.smartcampus.campusIntellect.enums.AcademicStatus;
import com.smartcampus.campusIntellect.enums.PromotionStatus;
import com.smartcampus.campusIntellect.enums.Semester;

@Data
public class StudentAcademicResponseDto {
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentCode;
    private Long departmentId;
    private String departmentName;
    private Long academicYearId;
    private String academicYearLabel;
    private Integer yearOfStudy;
    private Semester currentSemester;
    private AcademicStatus status;
    private PromotionStatus promotionStatus;
    private Double cgpa;
    private Double sgpaSem1;
    private Double sgpaSem2;
    private Double attendancePercentage;
    private Integer totalCredits;
    private Integer earnedCredits;
    private Integer totalAbsences;
    private Integer disciplinaryActions;
    private String remarks;
    private Boolean isPromoted;
    private Boolean isDetained;
    private Boolean isGraduated;
    private Boolean promotionEligible;
    private String promotionRemarks;
    private Integer backlogCount;
    private Long previousAcademicId;
    private Long nextAcademicId;
}
