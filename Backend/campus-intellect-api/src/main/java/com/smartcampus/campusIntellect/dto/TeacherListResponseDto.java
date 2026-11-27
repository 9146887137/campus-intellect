package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class TeacherListResponseDto {
    private Long id;
    private String teacherId;
    private String firstName;
    private String lastName;
    private String middleName;
    private String email;
    private String department;
    private String departmentName;
}

