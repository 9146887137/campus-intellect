package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class PerformanceDataDto {
    private String period;
    private Double averageScore;
    private Long totalStudents;
}
