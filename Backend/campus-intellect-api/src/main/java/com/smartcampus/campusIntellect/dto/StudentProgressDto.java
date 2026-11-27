package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class StudentProgressDto {
    private Long studentId;
    private String studentCode;
    private String studentName;
    private String email;
    private String phoneNumber;
    private LocalDate registrationDate;
    
    // Progress tracking
    private Boolean personalDetailsComplete;
    private Boolean educationDetailsComplete;
    private Boolean documentDetailsComplete;
    private Boolean feesDetailsComplete;
    
    private Integer completedSteps;
    private Integer totalSteps;
    private Double progressPercentage;
    
    private String currentStage; // PERSONAL_DETAILS, ACADEMIC_DETAILS, DOCUMENT_DETAILS, FEES_DETAILS
    private String departmentName;
    private String className;
    private Long daysSinceRegistration;
}
