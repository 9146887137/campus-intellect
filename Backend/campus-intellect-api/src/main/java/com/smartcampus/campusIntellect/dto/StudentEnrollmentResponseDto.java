package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;

import com.smartcampus.campusIntellect.enums.RegistrationStatus;

@Data
public class StudentEnrollmentResponseDto {
    
    private Long studentId;
    private String studentUniqueId;
    private String studentCode;
    
    private RegistrationStatus registrationStatus;
    private LocalDate registrationDate;
    private LocalDate registrationExpiryDate;
    
    // Progress Tracking
    private Boolean personalDetailsComplete;
    private Boolean educationDetailsComplete;
    private Boolean documentDetailsComplete;
    private Boolean feesDetailsComplete;
    
    private Integer completedSteps;
    private Integer totalSteps = 4;
    
    private String message;
    
    // Optional: Include details if needed
    private PersonalDetailsDto personalDetails;
    private List<EducationDetailsDto> educationDetails;
    private List<DocumentDetailsDto> documentDetails;
    private List<FeesDetailsDto> feesDetails;
}
