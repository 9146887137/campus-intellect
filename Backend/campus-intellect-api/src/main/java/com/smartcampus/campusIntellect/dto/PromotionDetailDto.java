package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import com.smartcampus.campusIntellect.enums.PromotionStatus;

@Data
public class PromotionDetailDto {
    private Long studentId;
    private String studentName;
    private String studentCode;
    private Integer currentYear;
    private Integer nextYear;
    private Double cgpa;
    private Double attendancePercentage;
    private PromotionStatus promotionStatus;
    private String promotionRemarks;
    private Boolean isEligible;
    private Boolean isPromoted;
    private Boolean isGraduated;
    private Boolean isDetained;
    private Integer backlogCount;
}
