package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class CreateTeacherGroupRequest {
    
    @NotBlank(message = "Group name is required")
    private String groupName;
    
    private String description;
    
    @NotNull(message = "Institution ID is required")
    private Long institutionId;
    
    private Long departmentId;
    
    @NotEmpty(message = "At least one member is required")
    private List<Long> memberIds;
    
    @NotNull(message = "Creator user ID is required")
    private Long creatorId;
}

