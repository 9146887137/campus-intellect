package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class TeacherDistributionDto {
    private Long departmentId;
    private String departmentName;
    private String color;
    private Long teacherCount;
    private Double percentage;
}
