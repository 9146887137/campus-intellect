package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class CreateStudentGroupRequest {
    @NotBlank(message = "Group name is required")
    private String groupName;
    private String description;
    @NotNull(message = "Institution ID is required")
    private Long institutionId;
    private Long departmentId;
    private Long subjectId;
    private Long classId;
    @NotNull(message = "Member IDs are required")
    private List<Long> memberIds;
    @NotNull(message = "Creator ID is required")
    private Long creatorId;
}
