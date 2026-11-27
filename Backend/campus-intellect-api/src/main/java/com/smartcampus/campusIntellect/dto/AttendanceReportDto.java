package com.smartcampus.campusIntellect.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AttendanceReportDto {
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentRollNo;
    private LocalDate attendanceDate;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private Long sessionId;
    private String sessionName;
    private String scanMethod;
    private Boolean mlFlagged;
    private Double mlAnomalyScore;
}
