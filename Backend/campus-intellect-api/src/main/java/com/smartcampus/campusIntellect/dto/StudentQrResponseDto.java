package com.smartcampus.campusIntellect.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class StudentQrResponseDto {
    private String qrPayload;  // Signed payload to encode as QR image
    private Long studentId;
    private LocalDate date;
    private String studentName;
}
