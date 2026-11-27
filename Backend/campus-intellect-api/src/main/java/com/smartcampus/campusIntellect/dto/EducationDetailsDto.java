package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

import com.smartcampus.campusIntellect.enums.EducationType;

@Data
public class EducationDetailsDto {
    
    private Long id; // For updates
    
    @NotNull(message = "Education type is required")
    private EducationType educationType;
    
    @NotBlank(message = "Board/University name is required")
    private String boardUniversity;
    
    @NotBlank(message = "Institution name is required")
    private String institutionName;
    
    private Integer passingYear;
    
    private BigDecimal percentage;
    
    private BigDecimal cgpa;
    
    private Integer marksObtained;
    
    private Integer totalMarks;
    
    private String rollNumber;
    
    private String certificateNumber;
    
    private String subjects; // Comma-separated or JSON
    
    private String remarks;
}
