package com.smartcampus.campusIntellect.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class SessionQrResponseDto {
    private String qrPayload;  // Signed payload to encode as QR image
    private Long sessionId;
    private String sessionName;
    private LocalDate date;
}
