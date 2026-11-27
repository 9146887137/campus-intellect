package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * OTP for attendance verification - sent to student's registered mobile.
 * Integrate SMS gateway (Twilio, MSG91, etc.) for production.
 */
@Entity
@Table(name = "ATTENDANCE_OTP")
@Data
public class AttendanceOtp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    @NotNull
    private Student student;

    @Column(name = "OTP", nullable = false, length = 6)
    private String otp;

    @Column(name = "EXPIRY_TIME", nullable = false)
    private LocalDateTime expiryTime;

    @Column(name = "USED")
    private Boolean used = false;
}
