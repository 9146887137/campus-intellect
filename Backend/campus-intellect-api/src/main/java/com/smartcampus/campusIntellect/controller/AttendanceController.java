package com.smartcampus.campusIntellect.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.DailyAttendanceCountDto;
import com.smartcampus.campusIntellect.dto.AttendanceCheckInRequestDto;
import com.smartcampus.campusIntellect.dto.SendOtpRequestDto;
import com.smartcampus.campusIntellect.dto.AttendanceReportDto;
import com.smartcampus.campusIntellect.dto.AttendanceSessionDto;
import com.smartcampus.campusIntellect.dto.CreateAttendanceSessionRequestDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.SessionQrResponseDto;
import com.smartcampus.campusIntellect.dto.StudentQrResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/attendance")
public interface AttendanceController {

    @GetMapping("/student/{studentId}/qr")
    ResponseEntity<ResponseDto<StudentQrResponseDto>> getStudentDailyQr(@PathVariable @NotNull Long studentId);

    @GetMapping("/session/{sessionId}")
    ResponseEntity<ResponseDto<AttendanceSessionDto>> getSession(@PathVariable @NotNull Long sessionId);

    @GetMapping("/session/{sessionId}/qr")
    ResponseEntity<ResponseDto<SessionQrResponseDto>> getSessionDailyQr(@PathVariable @NotNull Long sessionId);

    @PostMapping("/send-otp")
    ResponseEntity<ResponseDto<Void>> sendOtp(@RequestBody @Valid SendOtpRequestDto request);

    @PostMapping("/check-in")
    ResponseEntity<ResponseDto<Void>> checkIn(@RequestBody @Valid AttendanceCheckInRequestDto request);

    @GetMapping("/report/student/{studentId}")
    ResponseEntity<ResponseDto<List<AttendanceReportDto>>> getStudentReport(
            @PathVariable @NotNull Long studentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end);

    @GetMapping("/report/session/{sessionId}")
    ResponseEntity<ResponseDto<List<AttendanceReportDto>>> getSessionReport(
            @PathVariable @NotNull Long sessionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date);

    @GetMapping("/sessions")
    ResponseEntity<ResponseDto<List<AttendanceSessionDto>>> getSessions(@RequestParam @NotNull Long institutionId);

    @PostMapping("/sessions")
    ResponseEntity<ResponseDto<AttendanceSessionDto>> createSession(@RequestBody @Valid CreateAttendanceSessionRequestDto request);

    @GetMapping("/report/monthly")
    ResponseEntity<ResponseDto<List<DailyAttendanceCountDto>>> getMonthlyAttendance(
            @RequestParam @NotNull Long institutionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end);
}
