package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.util.List;

@Data
public class PromotionRequestDto {
    private Long academicYearId;
    private Long nextAcademicYearId;
    private Boolean autoPromote;           // If true, auto-promote eligible students
    private Boolean includeDetained;       // If true, also process detained students
    private List<Long> studentIds;         // Specific student IDs to promote (optional)
    private Boolean dryRun;                // If true, only simulate without saving
}
