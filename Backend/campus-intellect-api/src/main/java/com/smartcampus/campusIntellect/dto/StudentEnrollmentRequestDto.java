package com.smartcampus.campusIntellect.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class StudentEnrollmentRequestDto {
    
    // Step 1: Personal Details + Aadhar
    @Valid
    @NotNull(message = "Personal details are required")
    private PersonalDetailsDto personalDetails;
    
    // Step 2: Education Details (Optional - can be completed later)
    private List<@Valid EducationDetailsDto> educationDetails;
    
    // Step 3: Document Details (Optional - can be completed later)
    private List<@Valid DocumentDetailsDto> documentDetails;
    
    // Step 4: Fees Details (Optional - can be completed later)
    private List<@Valid FeesDetailsDto> feesDetails;
}
