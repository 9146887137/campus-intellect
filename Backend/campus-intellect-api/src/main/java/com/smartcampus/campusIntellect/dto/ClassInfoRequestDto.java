package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import com.smartcampus.campusIntellect.enums.ClassType;

@Data
public class ClassInfoRequestDto {
    
    @NotNull(message = "Institution ID is required")
    private Long institutionId;
    
    @NotNull(message = "Department ID is required")
    private Long departmentId;
    
    @NotBlank(message = "Class name is required")
    private String className;
    
    @NotNull(message = "Academic year is required")
    private Integer academicYear;
    
    @NotBlank(message = "Section is required")
    private String section;
    
    @NotNull(message = "Class type is required")
    private ClassType classType;
    
    private String description;
    
    private Integer maxStudents;
    
    private Long classTeacherId; // Teacher ID to assign as class teacher
}
