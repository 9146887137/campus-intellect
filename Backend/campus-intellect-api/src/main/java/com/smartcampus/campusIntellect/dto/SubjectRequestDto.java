package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import com.smartcampus.campusIntellect.enums.AcademicType;

@Data
public class SubjectRequestDto {
    
    @NotNull(message = "Class ID is required")
    private Long classId;
    
    @NotBlank(message = "Subject name is required")
    private String subjectName;
    
    @NotBlank(message = "Subject code is required")
    private String subjectCode;
    
    @NotNull(message = "Academic type is required")
    private AcademicType academicType;
    
    private String description;
    
    private Integer credits;
    
    private Integer maxMarks;
    
    private Long subjectTeacherId; // Teacher ID to assign as subject teacher
}
