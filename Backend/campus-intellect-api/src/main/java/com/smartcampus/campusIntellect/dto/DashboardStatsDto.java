package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class DashboardStatsDto {
    private Long totalTeachers;
    private Long totalStudents;
    private Long totalDepartments;
    private Long totalClasses;
    private Long activeStudents;
    private Long activeTeachers;
    private Double averagePerformance;
    private Double passPercentage;
}
