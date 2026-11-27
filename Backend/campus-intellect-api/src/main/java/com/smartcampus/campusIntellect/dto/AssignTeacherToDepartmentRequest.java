package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class AssignTeacherToDepartmentRequest {
    
    @NotNull(message = "Department ID is required")
    private Long departmentId;
    
    @NotNull(message = "Teacher IDs are required")
    private List<Long> teacherIds;
    
    private Long hodId; // Optional: Teacher ID to set as HOD (only one allowed)
}
