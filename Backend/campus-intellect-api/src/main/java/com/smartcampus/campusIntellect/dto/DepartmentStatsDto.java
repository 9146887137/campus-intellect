package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class DepartmentStatsDto {
    private Long departmentId;
    private String departmentName;
    private Long studentCount;
    private Long teacherCount;
    private Double averagePerformance;
}
