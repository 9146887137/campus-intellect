package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class DepartmentResponseDto {
    private Long id;
    private String uniqueId;
    private String name;
    private String departmentCode;
    private String description;
    private Long institutionId;
    private String institutionName;
    private Long hodId;
    private String hodName;
    private Integer teachersCount;
    private Integer classesCount;
}
