package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Records a student's attendance (check-in) for a given date and session.
 * Supports both: student scanning location QR, or staff scanning student's daily QR.
 */
@Entity
@Table(name = "STUDENT_ATTENDANCE")
@Data
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class StudentAttendance extends Base {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    @NotNull(message = "Student is required")
    private Student student;

    @NotNull(message = "Attendance date is required")
    @Column(name = "ATTENDANCE_DATE", nullable = false)
    private LocalDate attendanceDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SESSION_FK")
    private AttendanceSession session;

    @Column(name = "CHECK_IN_TIME")
    private LocalDateTime checkInTime;

    @Column(name = "CHECK_OUT_TIME")
    private LocalDateTime checkOutTime;

    @Column(name = "SCAN_METHOD", length = 20)
    private String scanMethod; // STUDENT_SCAN, STAFF_SCAN, MANUAL

    @Column(name = "DEVICE_INFO", length = 255)
    private String deviceInfo;

    @Column(name = "ML_ANOMALY_SCORE")
    private Double mlAnomalyScore; // 0-1, higher = more suspicious

    @Column(name = "ML_FLAGGED")
    private Boolean mlFlagged = false;
}
