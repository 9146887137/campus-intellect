package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class TeacherMemberDto {
    private Long id;
    private Long teacherId;
    private String teacherName;
    private String email;
    private String department;
    private Boolean isOwner;
}

