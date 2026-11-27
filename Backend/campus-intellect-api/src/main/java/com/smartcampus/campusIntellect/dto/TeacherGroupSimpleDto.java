package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class TeacherGroupSimpleDto {
    private Long id;
    private String groupName;
    private Integer memberCount;
}
