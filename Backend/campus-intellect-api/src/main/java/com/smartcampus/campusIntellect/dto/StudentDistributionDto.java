package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class StudentDistributionDto {
    private Long departmentId;
    private String departmentName;
    private String color;
    private Long studentCount;
    private Double percentage;
}
