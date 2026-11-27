package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class AdmissionActivityDto {
    private Long studentId;
    private String studentCode;
    private String studentName;
    private String activityType; // REGISTERED, STAGE_COMPLETED, ENROLLMENT_COMPLETED
    private LocalDate activityDate;
    private String description;
    private String departmentName;
}
