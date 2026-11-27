package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class StudentMemberDto {
    private Long id;
    private Long studentId;
    private String studentName;
    private String email;
    private String studentIdCode;
    private Boolean isOwner;
}
