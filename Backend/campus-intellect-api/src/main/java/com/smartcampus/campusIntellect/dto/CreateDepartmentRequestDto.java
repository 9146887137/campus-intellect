package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

/**
 * DTO for creating a department with teachers and classes
 */
@Data
public class CreateDepartmentRequestDto {
    
    @NotBlank(message = "Department name is required")
    private String name;
    
    @NotBlank(message = "Department code is required")
    private String departmentCode;
    
    private String description;
    
    @NotNull(message = "Institution ID is required")
    private Long institutionId;
    
    // HOD information
    private Long hodId; // Teacher ID to set as HOD
    
    // Teachers to assign to department
    private List<Long> teacherIds; // List of teacher IDs to assign to department
    
    // Classes to create for this department
    private List<ClassInfoRequestDto> classes; // Classes to create along with department
}
