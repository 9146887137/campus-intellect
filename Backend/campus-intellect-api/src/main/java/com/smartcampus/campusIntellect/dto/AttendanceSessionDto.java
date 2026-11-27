package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class AttendanceSessionDto {
    private Long id;
    private String name;
    private String description;
    private String locationCode;
    private Long institutionId;
    private Long classId;
    private String className;
}
