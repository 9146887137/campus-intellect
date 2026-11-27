package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class TopperDto {
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private String department;
    private String className;
    private Double score;
    private Long rank;
}
