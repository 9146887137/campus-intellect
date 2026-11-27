package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

@Data
public class GenerateDepartmentCodeRequest {
    
    @NotNull(message = "Department name is required")
    private String departmentName;
    
    @NotNull(message = "Institution ID is required")
    private Long institutionId;
}
