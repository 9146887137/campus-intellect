package com.smartcampus.campusIntellect.service.impl;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.dto.AttendanceCheckInRequestDto;
import com.smartcampus.campusIntellect.dto.AttendanceReportDto;
import com.smartcampus.campusIntellect.dto.AttendanceSessionDto;
import com.smartcampus.campusIntellect.dto.DailyAttendanceCountDto;
import com.smartcampus.campusIntellect.dto.CreateAttendanceSessionRequestDto;
import com.smartcampus.campusIntellect.dto.StudentQrResponseDto;
import com.smartcampus.campusIntellect.dto.SessionQrResponseDto;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.AttendanceOtp;
import com.smartcampus.campusIntellect.model.AttendanceSession;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.StudentAttendance;
import com.smartcampus.campusIntellect.repository.AttendanceOtpRepository;
import com.smartcampus.campusIntellect.repository.AttendanceSessionRepository;
import com.smartcampus.campusIntellect.repository.ClassInfoRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.StudentAttendanceRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.service.AttendanceQrService;
import com.smartcampus.campusIntellect.service.AttendanceService;
import com.smartcampus.campusIntellect.service.AttendanceQrService.QrPayload;
import com.smartcampus.campusIntellect.service.SmsService;

@Service
public class AttendanceServiceImpl implements AttendanceService {

    @Autowired
    private AttendanceQrService qrService;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AttendanceSessionRepository sessionRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private ClassInfoRepository classInfoRepository;

    @Autowired
    private StudentAttendanceRepository attendanceRepository;

    @Autowired
    private AttendanceOtpRepository otpRepository;

    @Autowired(required = false)
    private SmsService smsService;

    private static final Logger log = LoggerFactory.getLogger(AttendanceServiceImpl.class);
    private static final int OTP_EXPIRY_MINUTES = 5;

    @Override
    @Transactional
    public void sendOtp(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found: " + studentId));
        String phone = student.getPhoneNumber();
        if (phone == null || phone.trim().isEmpty()) {
            throw new BusinessException("Student has no registered mobile number. Please update student profile.");
        }
        String otp = String.format("%06d", new SecureRandom().nextInt(999999));
        LocalDateTime expiry = LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES);
        AttendanceOtp entity = new AttendanceOtp();
        entity.setStudent(student);
        entity.setOtp(otp);
        entity.setExpiryTime(expiry);
        otpRepository.save(entity);
        boolean sent = false;
        if (smsService != null) {
            sent = smsService.sendOtp(phone, otp);
        }
        if (!sent) {
            log.info("OTP for student {} (phone {}): {} - valid for {} min. Enable attendance.sms.enabled=true and configure MSG91 for real SMS.", studentId, phone, otp, OTP_EXPIRY_MINUTES);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public StudentQrResponseDto getStudentDailyQr(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found: " + studentId));
        Long instId = student.getInstitution().getId();
        LocalDate today = LocalDate.now();
        String payload = qrService.generateStudentQrPayload(studentId, instId, today);
        StudentQrResponseDto dto = new StudentQrResponseDto();
        dto.setQrPayload(payload);
        dto.setStudentId(studentId);
        dto.setDate(today);
        dto.setStudentName(student.getFirstName() + " " + student.getLastName());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSessionDto getSession(Long sessionId) {
        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException("Session not found: " + sessionId));
        return toSessionDto(session);
    }

    @Override
    @Transactional(readOnly = true)
    public SessionQrResponseDto getSessionDailyQr(Long sessionId) {
        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException("Session not found: " + sessionId));
        Long instId = session.getInstitution().getId();
        LocalDate today = LocalDate.now();
        String payload = qrService.generateSessionQrPayload(sessionId, instId, today);
        SessionQrResponseDto dto = new SessionQrResponseDto();
        dto.setQrPayload(payload);
        dto.setSessionId(sessionId);
        dto.setSessionName(session.getName());
        dto.setDate(today);
        return dto;
    }

    @Override
    @Transactional
    public void checkIn(AttendanceCheckInRequestDto request) {
        QrPayload payload = qrService.validateAndParse(request.getQrPayload());
        if (payload == null) {
            throw new BusinessException("Invalid or expired QR code. Please scan again.");
        }

        LocalDate today = LocalDate.now();
        if (!today.toString().equals(payload.d)) {
            throw new BusinessException("QR code is not valid for today. A new QR is generated daily.");
        }

        Long studentId;
        Long sessionId = null;

        if ("SESSION".equals(payload.t)) {
            sessionId = payload.s;
            studentId = request.getStudentId();
            String otp = request.getOtp();
            if (otp == null || otp.trim().isEmpty()) {
                throw new BusinessException("OTP is required. Click 'Send OTP' to receive it on your registered mobile.");
            }
            AttendanceOtp validOtp = otpRepository.findValidOtp(studentId, otp.trim(), LocalDateTime.now())
                    .orElseThrow(() -> new BusinessException("Invalid or expired OTP. Please request a new one."));
            validOtp.setUsed(true);
            otpRepository.save(validOtp);
            AttendanceSession session = sessionRepository.findById(sessionId)
                    .orElseThrow(() -> new BusinessException("Invalid session in QR"));
            if (!session.getInstitution().getId().equals(payload.i)) {
                throw new BusinessException("Session does not belong to your institution");
            }
        } else if ("STUDENT".equals(payload.t)) {
            studentId = payload.s;
            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() -> new BusinessException("Invalid student in QR"));
            if (!student.getInstitution().getId().equals(payload.i)) {
                throw new BusinessException("Student does not belong to your institution");
            }
        } else {
            throw new BusinessException("Invalid QR type");
        }

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found"));

        if (attendanceRepository.findByStudentAndDateAndSession(studentId, today, sessionId).isPresent()) {
            throw new BusinessException("Attendance already recorded for today");
        }

        double anomalyScore = computeAnomalyScore(studentId, sessionId, today, request.getDeviceInfo());
        boolean flagged = anomalyScore > 0.7;

        StudentAttendance att = new StudentAttendance();
        att.setStudent(student);
        att.setAttendanceDate(today);
        if (sessionId != null) {
            att.setSession(sessionRepository.findById(sessionId).orElse(null));
        }
        att.setCheckInTime(LocalDateTime.now());
        att.setScanMethod(request.getScanMethod());
        att.setDeviceInfo(request.getDeviceInfo());
        att.setMlAnomalyScore(anomalyScore);
        att.setMlFlagged(flagged);
        attendanceRepository.save(att);
    }

    @Override
    public double computeAnomalyScore(Long studentId, Long sessionId, LocalDate date, String deviceInfo) {
        long sameDayCount = attendanceRepository.findByStudentAndDateRange(studentId, date, date).size();
        if (sameDayCount > 0) return 0.9;
        return 0.0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceReportDto> getStudentReport(Long studentId, LocalDate start, LocalDate end) {
        return attendanceRepository.findByStudentAndDateRange(studentId, start, end)
                .stream()
                .map(this::toReportDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AttendanceSessionDto createSession(CreateAttendanceSessionRequestDto request) {
        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
                .orElseThrow(() -> new BusinessException("Institution not found: " + request.getInstitutionId()));
        AttendanceSession session = new AttendanceSession();
        session.setName(request.getName());
        session.setDescription(request.getDescription());
        session.setLocationCode(request.getLocationCode());
        session.setInstitution(institution);
        if (request.getClassId() != null) {
            classInfoRepository.findById(request.getClassId()).ifPresent(session::setClassInfo);
        }
        session.setIsActive(true);
        session = sessionRepository.save(session);
        return toSessionDto(session);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceSessionDto> getSessions(Long institutionId) {
        return sessionRepository.findByInstitutionId(institutionId)
                .stream()
                .map(this::toSessionDto)
                .collect(Collectors.toList());
    }

    private AttendanceSessionDto toSessionDto(AttendanceSession s) {
        AttendanceSessionDto dto = new AttendanceSessionDto();
        dto.setId(s.getId());
        dto.setName(s.getName());
        dto.setDescription(s.getDescription());
        dto.setLocationCode(s.getLocationCode());
        dto.setInstitutionId(s.getInstitution().getId());
        if (s.getClassInfo() != null) {
            dto.setClassId(s.getClassInfo().getId());
            dto.setClassName(s.getClassInfo().getClassName() + " " + (s.getClassInfo().getSection() != null ? s.getClassInfo().getSection() : ""));
        }
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceReportDto> getSessionReport(Long sessionId, LocalDate date) {
        return attendanceRepository.findBySessionAndDate(sessionId, date)
                .stream()
                .map(this::toReportDto)
                .collect(Collectors.toList());
    }

    private AttendanceReportDto toReportDto(StudentAttendance a) {
        AttendanceReportDto dto = new AttendanceReportDto();
        dto.setId(a.getId());
        dto.setStudentId(a.getStudent().getId());
        dto.setStudentName(a.getStudent().getFirstName() + " " + a.getStudent().getLastName());
        dto.setStudentRollNo(a.getStudent().getStudentId());
        dto.setAttendanceDate(a.getAttendanceDate());
        dto.setCheckInTime(a.getCheckInTime());
        dto.setCheckOutTime(a.getCheckOutTime());
        if (a.getSession() != null) {
            dto.setSessionId(a.getSession().getId());
            dto.setSessionName(a.getSession().getName());
        }
        dto.setScanMethod(a.getScanMethod());
        dto.setMlFlagged(a.getMlFlagged());
        dto.setMlAnomalyScore(a.getMlAnomalyScore());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DailyAttendanceCountDto> getDailyAttendanceCounts(Long institutionId, LocalDate start, LocalDate end) {
        List<Object[]> rows = attendanceRepository.findDailyCountsByInstitutionAndDateRange(institutionId, start, end);
        return rows.stream()
                .map(row -> new DailyAttendanceCountDto((LocalDate) row[0], ((Number) row[1]).longValue()))
                .collect(Collectors.toList());
    }
}
