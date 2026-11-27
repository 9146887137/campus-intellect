package com.smartcampus.campusIntellect.controller.impl;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.AttendanceController;
import com.smartcampus.campusIntellect.dto.AttendanceCheckInRequestDto;
import com.smartcampus.campusIntellect.dto.AttendanceReportDto;
import com.smartcampus.campusIntellect.dto.AttendanceSessionDto;
import com.smartcampus.campusIntellect.dto.DailyAttendanceCountDto;
import com.smartcampus.campusIntellect.dto.CreateAttendanceSessionRequestDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.SessionQrResponseDto;
import com.smartcampus.campusIntellect.dto.StudentQrResponseDto;
import com.smartcampus.campusIntellect.service.AttendanceService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@RestController("attendanceController")
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class AttendanceControllerImpl implements AttendanceController {

    private final AttendanceService attendanceService;

    @Override
    @GetMapping("/student/{studentId}/qr")
    public ResponseEntity<ResponseDto<StudentQrResponseDto>> getStudentDailyQr(@PathVariable @NotNull Long studentId) {
        try {
            StudentQrResponseDto response = attendanceService.getStudentDailyQr(studentId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "QR generated successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<ResponseDto<AttendanceSessionDto>> getSession(@PathVariable @NotNull Long sessionId) {
        try {
            AttendanceSessionDto response = attendanceService.getSession(sessionId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Session retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @GetMapping("/session/{sessionId}/qr")
    public ResponseEntity<ResponseDto<SessionQrResponseDto>> getSessionDailyQr(@PathVariable @NotNull Long sessionId) {
        try {
            SessionQrResponseDto response = attendanceService.getSessionDailyQr(sessionId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "QR generated successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @PostMapping("/send-otp")
    public ResponseEntity<ResponseDto<Void>> sendOtp(@RequestBody @Valid com.smartcampus.campusIntellect.dto.SendOtpRequestDto request) {
        try {
            attendanceService.sendOtp(request.getStudentId());
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "OTP sent to registered mobile"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @PostMapping("/check-in")
    public ResponseEntity<ResponseDto<Void>> checkIn(@RequestBody @Valid AttendanceCheckInRequestDto request) {
        try {
            attendanceService.checkIn(request);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Attendance recorded successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @GetMapping("/report/student/{studentId}")
    public ResponseEntity<ResponseDto<List<AttendanceReportDto>>> getStudentReport(
            @PathVariable @NotNull Long studentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        try {
            List<AttendanceReportDto> response = attendanceService.getStudentReport(studentId, start, end);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Report retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @GetMapping("/sessions")
    public ResponseEntity<ResponseDto<List<AttendanceSessionDto>>> getSessions(@RequestParam @NotNull Long institutionId) {
        try {
            List<AttendanceSessionDto> response = attendanceService.getSessions(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Sessions retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @PostMapping("/sessions")
    public ResponseEntity<ResponseDto<AttendanceSessionDto>> createSession(@RequestBody @Valid CreateAttendanceSessionRequestDto request) {
        try {
            AttendanceSessionDto response = attendanceService.createSession(request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Session created"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @GetMapping("/report/session/{sessionId}")
    public ResponseEntity<ResponseDto<List<AttendanceReportDto>>> getSessionReport(
            @PathVariable @NotNull Long sessionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        try {
            List<AttendanceReportDto> response = attendanceService.getSessionReport(sessionId, date);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Report retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @GetMapping("/report/monthly")
    public ResponseEntity<ResponseDto<List<DailyAttendanceCountDto>>> getMonthlyAttendance(
            @RequestParam @NotNull Long institutionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        try {
            List<DailyAttendanceCountDto> response = attendanceService.getDailyAttendanceCounts(institutionId, start, end);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Monthly report retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
