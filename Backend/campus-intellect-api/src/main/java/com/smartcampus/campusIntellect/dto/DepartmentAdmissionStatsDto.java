package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class DepartmentAdmissionStatsDto {
    private Long departmentId;
    private String departmentName;
    private Long totalRegistrations;
    private Long pendingAdmissions;
    private Long inProgressAdmissions;
    private Long completedAdmissions;
    private Double completionPercentage;
}
