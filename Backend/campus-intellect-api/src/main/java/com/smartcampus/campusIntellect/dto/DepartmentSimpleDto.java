package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class DepartmentSimpleDto {
    private Long id;
    private String uniqueId;
    private String name;
    private String departmentCode;
    private String description;
    private Long institutionId;
    private String institutionName;
}
