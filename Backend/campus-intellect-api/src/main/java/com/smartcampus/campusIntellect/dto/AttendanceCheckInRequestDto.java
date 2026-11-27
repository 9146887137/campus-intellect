package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AttendanceCheckInRequestDto {

    /** Scanned QR payload (from student QR or session QR) */
    @NotBlank(message = "QR payload is required")
    private String qrPayload;

    /** When student scans session QR: studentId from auth. When staff scans student QR: studentId from QR */
    @NotNull(message = "Student ID is required")
    private Long studentId;

    /** STUDENT_SCAN = student scanned location QR. STAFF_SCAN = staff scanned student's QR */
    @NotBlank(message = "Scan method is required")
    private String scanMethod;

    /** Optional: device info for ML/fraud detection */
    private String deviceInfo;

    /** OTP for session scan - required when student scans session QR (sent to registered mobile) */
    private String otp;
}
