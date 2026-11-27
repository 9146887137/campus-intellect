package com.smartcampus.campusIntellect.service;

import java.time.LocalDate;
import java.util.List;

import com.smartcampus.campusIntellect.dto.AttendanceCheckInRequestDto;
import com.smartcampus.campusIntellect.dto.AttendanceReportDto;
import com.smartcampus.campusIntellect.dto.StudentQrResponseDto;
import com.smartcampus.campusIntellect.dto.SessionQrResponseDto;

public interface AttendanceService {

    /** Get student's daily QR payload (student displays on phone, staff scans) */
    StudentQrResponseDto getStudentDailyQr(Long studentId);

    /** Get session by ID (includes classId for filtering students) */
    com.smartcampus.campusIntellect.dto.AttendanceSessionDto getSession(Long sessionId);

    /** Get session's daily QR payload (displayed at location, student scans) */
    SessionQrResponseDto getSessionDailyQr(Long sessionId);

    /** Send OTP to student's registered mobile for attendance verification */
    void sendOtp(Long studentId);

    /** Check-in: student scanned location QR, or staff scanned student QR */
    void checkIn(AttendanceCheckInRequestDto request);

    /** ML-based anomaly score for a check-in (0-1, higher = suspicious) */
    double computeAnomalyScore(Long studentId, Long sessionId, LocalDate date, String deviceInfo);

    /** Get attendance records for a student (count by student) */
    List<AttendanceReportDto> getStudentReport(Long studentId, LocalDate start, LocalDate end);

    /** Get attendance report for a session/date */
    List<AttendanceReportDto> getSessionReport(Long sessionId, LocalDate date);

    /** Get all attendance sessions for institution */
    java.util.List<com.smartcampus.campusIntellect.dto.AttendanceSessionDto> getSessions(Long institutionId);

    /** Create a new attendance session */
    com.smartcampus.campusIntellect.dto.AttendanceSessionDto createSession(com.smartcampus.campusIntellect.dto.CreateAttendanceSessionRequestDto request);

    /** Get daily attendance counts for institution in date range (for monthly charts) */
    List<com.smartcampus.campusIntellect.dto.DailyAttendanceCountDto> getDailyAttendanceCounts(Long institutionId, LocalDate start, LocalDate end);
}
