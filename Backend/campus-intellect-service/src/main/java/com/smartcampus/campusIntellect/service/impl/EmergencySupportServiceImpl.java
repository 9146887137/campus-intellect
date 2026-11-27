package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.dto.EmergencySupportEmailParams;
import com.smartcampus.campusIntellect.dto.EmergencySupportRequestDto;
import com.smartcampus.campusIntellect.dto.EmergencySupportResponseDto;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.*;
import com.smartcampus.campusIntellect.repository.EmergencySupportDocumentRepository;
import com.smartcampus.campusIntellect.repository.EmergencySupportRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.service.EmergencySupportService;
import com.smartcampus.campusIntellect.service.NotificationIntegrationService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class EmergencySupportServiceImpl implements EmergencySupportService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EmergencySupportServiceImpl.class);
    private static final String DEFAULT_DASHBOARD_LINK = "https://campusintellect.com/login";

    @Autowired
    private EmergencySupportRepository emergencySupportRepository;
    @Autowired
    private EmergencySupportDocumentRepository emergencySupportDocumentRepository;
    @Autowired
    private StudentRepository studentRepository;
    @Autowired
    private InstitutionRepository institutionRepository;
    @Autowired
    private SecurityContextUtils securityContextUtils;
    @Autowired
    private NotificationIntegrationService notificationIntegrationService;

    @Value("${app.dashboard.url:" + DEFAULT_DASHBOARD_LINK + "}")
    private String dashboardUrl;

    @Override
    @Transactional
    public EmergencySupportResponseDto create(EmergencySupportRequestDto request) {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("You must be logged in to create an emergency support request.");
        }

        Student student = studentRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BusinessException("No student profile found for the logged-in user. Only students can create emergency support requests."));

        Institution institution = student.getInstitution() != null
                ? institutionRepository.findByLongId(student.getInstitution().getId()).orElseThrow(() -> new BusinessException("Institution not found."))
                : null;
        if (institution == null) {
            throw new BusinessException("Student is not associated with an institution.");
        }

        EmergencySupport support = new EmergencySupport();
        support.setUniqueId("ES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        support.setInstitution(institution);
        support.setStudent(student);
        support.setTitle(request.getTitle() != null ? request.getTitle().trim() : "");
        support.setDescription(request.getDescription());
        support.setEmergencyType(request.getEmergencyType() != null ? request.getEmergencyType() : "OTHER");
        support.setCategory(request.getCategory() != null ? request.getCategory() : "SUPPORT_NEEDED");
        support.setPriority(request.getPriority() != null ? request.getPriority() : "HIGH");
        support.setStatus(request.getStatus() != null ? request.getStatus() : "OPEN");
        support.setLatitude(request.getLatitude());
        support.setLongitude(request.getLongitude());
        support.setLocationAddress(request.getLocationAddress());
        support.setCommentText(request.getCommentText());
        support.setDueDate(request.getDueDate());
        support.setCreator(currentUser);

        if (request.getLatitude() != null && request.getLongitude() != null) {
            support.setMapLink(String.format("https://www.google.com/maps?q=%s,%s", request.getLatitude(), request.getLongitude()));
        }

        support = emergencySupportRepository.save(support);
        log.info("Emergency support created: {} by student {}", support.getUniqueId(), student.getStudentId());

        sendEmailNotifications(support, student, institution);

        return mapToResponseDto(support);
    }

    private void sendEmailNotifications(EmergencySupport support, Student student, Institution institution) {
        String studentName = (student.getFirstName() != null ? student.getFirstName() : "") + " " + (student.getLastName() != null ? student.getLastName() : "").trim();
        if (studentName.trim().isEmpty()) studentName = student.getStudentId();
        String deptName = student.getDepartment() != null ? student.getDepartment().getName() : "N/A";
        String className = student.getClassInfo() != null && student.getClassInfo().getClassName() != null
                ? student.getClassInfo().getClassName() + (student.getClassInfo().getSection() != null ? " - " + student.getClassInfo().getSection() : "")
                : "N/A";
        String institutionName = institution.getName() != null ? institution.getName() : "Campus Intellect";

        try {
            if (student.getDepartment() != null && student.getDepartment().getHod() != null) {
                Teacher hod = student.getDepartment().getHod();
                if (hod.getEmail() != null && !hod.getEmail().isBlank()) {
                    EmergencySupportEmailParams params = EmergencySupportEmailParams.builder()
                            .toEmail(hod.getEmail())
                            .recipientName((hod.getFirstName() != null ? hod.getFirstName() : "") + " " + (hod.getLastName() != null ? hod.getLastName() : ""))
                            .recipientRole("Head of Department")
                            .studentName(studentName)
                            .studentId(student.getStudentId())
                            .departmentName(deptName)
                            .className(className)
                            .title(support.getTitle())
                            .description(support.getDescription())
                            .emergencyType(support.getEmergencyType())
                            .priority(support.getPriority())
                            .mapLink(support.getMapLink())
                            .locationAddress(support.getLocationAddress())
                            .institutionName(institutionName)
                            .dashboardLink(dashboardUrl)
                            .build();
                    notificationIntegrationService.sendEmergencySupportEmail(params);
                    log.info("Emergency support email sent to HOD: {}", hod.getEmail());
                }
            }

            if (student.getClassInfo() != null && student.getClassInfo().getClassTeacher() != null) {
                Teacher classTeacher = student.getClassInfo().getClassTeacher();
                if (classTeacher.getEmail() != null && !classTeacher.getEmail().isBlank()) {
                    EmergencySupportEmailParams params = EmergencySupportEmailParams.builder()
                            .toEmail(classTeacher.getEmail())
                            .recipientName((classTeacher.getFirstName() != null ? classTeacher.getFirstName() : "") + " " + (classTeacher.getLastName() != null ? classTeacher.getLastName() : ""))
                            .recipientRole("Class Teacher")
                            .studentName(studentName)
                            .studentId(student.getStudentId())
                            .departmentName(deptName)
                            .className(className)
                            .title(support.getTitle())
                            .description(support.getDescription())
                            .emergencyType(support.getEmergencyType())
                            .priority(support.getPriority())
                            .mapLink(support.getMapLink())
                            .locationAddress(support.getLocationAddress())
                            .institutionName(institutionName)
                            .dashboardLink(dashboardUrl)
                            .build();
                    notificationIntegrationService.sendEmergencySupportEmail(params);
                    log.info("Emergency support email sent to Class Teacher: {}", classTeacher.getEmail());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to send emergency support email notifications: {}", e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmergencySupportResponseDto> getAllByInstitutionId(Long institutionId, String category) {
        List<EmergencySupport> list;
        if (securityContextUtils.isTeacherOrHodWithDepartmentScope()) {
            Long deptId = securityContextUtils.getCurrentUserDepartmentId();
            if (deptId != null) {
                list = category != null && !category.isBlank()
                        ? emergencySupportRepository.findAllByInstitutionIdAndStudentDepartmentIdAndCategory(institutionId, deptId, category)
                        : emergencySupportRepository.findAllByInstitutionIdAndStudentDepartmentId(institutionId, deptId);
            } else {
                list = List.of();
            }
        } else {
            list = category != null && !category.isBlank()
                    ? emergencySupportRepository.findAllByInstitutionIdAndCategory(institutionId, category)
                    : emergencySupportRepository.findAllByInstitutionId(institutionId);
        }
        return list.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmergencySupportResponseDto> getAllByStudentId(Long studentId) {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("You must be logged in to view support requests.");
        }
        if (!currentUser.getRoles().contains(User.Role.STUDENT)) {
            throw new BusinessException("Only students can use this endpoint. Use institution endpoint to view all support.");
        }
        Student currentStudent = studentRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BusinessException("No student profile found for the logged-in user."));
        Long effectiveStudentId = currentStudent.getId();
        return emergencySupportRepository.findAllByStudentId(effectiveStudentId).stream()
                .map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public EmergencySupportResponseDto getById(Long id) {
        EmergencySupport support = emergencySupportRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Emergency support not found with id: " + id));
        return mapToResponseDto(support);
    }

    @Override
    @Transactional
    public EmergencySupportResponseDto updateStatus(Long id, String status) {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("You must be logged in to update status.");
        }
        var proj = emergencySupportRepository.findProjectionById(id)
                .orElseThrow(() -> new BusinessException("Emergency support not found with id: " + id));

        String newStatus = status != null ? status.toUpperCase().trim() : "";
        boolean isOwner = proj.getStudentUserId() != null && proj.getStudentUserId().equals(currentUser.getId());
        boolean isAdminOrStaff = currentUser.getRoles().stream()
                .anyMatch(r -> java.util.Set.of(
                        com.smartcampus.campusIntellect.model.User.Role.ADMIN,
                        com.smartcampus.campusIntellect.model.User.Role.SUPER_ADMIN,
                        com.smartcampus.campusIntellect.model.User.Role.INSTITUTION_ADMIN,
                        com.smartcampus.campusIntellect.model.User.Role.DEPARTMENT_ADMIN,
                        com.smartcampus.campusIntellect.model.User.Role.HOD,
                        com.smartcampus.campusIntellect.model.User.Role.TEACHER,
                        com.smartcampus.campusIntellect.model.User.Role.PROFESSOR
                ).contains(r));

        if ("WITHDRAWN".equals(newStatus)) {
            if (!isOwner) {
                throw new BusinessException("Only the requesting student can withdraw this support request.");
            }
            if (!"OPEN".equals(proj.getStatus())) {
                throw new BusinessException("Only OPEN requests can be withdrawn.");
            }
        } else if ("RESOLVED".equals(newStatus) || "CLOSED".equals(newStatus) || "IN_PROGRESS".equals(newStatus)) {
            if (!isAdminOrStaff) {
                throw new BusinessException("Only admins or staff can resolve or update status.");
            }
        } else {
            throw new BusinessException("Invalid status: " + status);
        }

        int updated = emergencySupportRepository.updateStatusById(id, newStatus);
        if (updated == 0) {
            throw new BusinessException("Emergency support not found or update failed");
        }
        log.info("Emergency support {} status updated to {} by user {}", proj.getUniqueId(), newStatus, currentUser.getId());
        return projectionToResponseDto(proj, newStatus);
    }

    private EmergencySupportResponseDto projectionToResponseDto(
            com.smartcampus.campusIntellect.repository.projection.EmergencySupportProjection p, String status) {
        User currentUser = securityContextUtils.getCurrentUser();
        boolean isOwner = currentUser != null && p.getStudentUserId() != null
                && p.getStudentUserId().equals(currentUser.getId());
        String studentName = (p.getStudentFirstName() != null ? p.getStudentFirstName() : "") + " "
                + (p.getStudentLastName() != null ? p.getStudentLastName() : "");
        if (studentName.trim().isEmpty()) studentName = p.getStudentIdCode() != null ? p.getStudentIdCode() : "";
        int attachmentCount = (int) emergencySupportDocumentRepository.countByEmergencySupportId(p.getId());
        return EmergencySupportResponseDto.builder()
                .id(p.getId())
                .uniqueId(p.getUniqueId())
                .institutionId(p.getInstitutionId())
                .institutionName(p.getInstitutionName())
                .institutionLatitude(p.getInstitutionLatitude())
                .institutionLongitude(p.getInstitutionLongitude())
                .studentId(p.getStudentId())
                .studentName(studentName.trim())
                .studentIdCode(p.getStudentIdCode())
                .title(p.getTitle())
                .description(p.getDescription())
                .emergencyType(p.getEmergencyType())
                .category(p.getCategory())
                .priority(p.getPriority())
                .status(status)
                .latitude(p.getLatitude())
                .longitude(p.getLongitude())
                .locationAddress(p.getLocationAddress())
                .mapLink(p.getMapLink())
                .commentText(p.getCommentText())
                .dueDate(p.getDueDate())
                .createdTime(p.getCreatedTime() != null ? LocalDateTime.ofInstant(p.getCreatedTime().toInstant(), ZoneId.systemDefault()) : null)
                .attachmentCount(attachmentCount)
                .commentCount(0)
                .isOwner(isOwner)
                .build();
    }

    private EmergencySupportResponseDto mapToResponseDto(EmergencySupport e) {
        User currentUser = securityContextUtils.getCurrentUser();
        boolean isOwner = currentUser != null && e.getStudent().getUser() != null
                && e.getStudent().getUser().getId().equals(currentUser.getId());
        String studentName = (e.getStudent().getFirstName() != null ? e.getStudent().getFirstName() : "") + " " + (e.getStudent().getLastName() != null ? e.getStudent().getLastName() : "");
        if (studentName.trim().isEmpty()) studentName = e.getStudent().getStudentId();
        int attachmentCount = (int) emergencySupportDocumentRepository.countByEmergencySupportId(e.getId());
        return EmergencySupportResponseDto.builder()
                .id(e.getId())
                .uniqueId(e.getUniqueId())
                .institutionId(e.getInstitution().getId())
                .institutionName(e.getInstitution().getName())
                .institutionLatitude(e.getInstitution().getLatitude())
                .institutionLongitude(e.getInstitution().getLongitude())
                .studentId(e.getStudent().getId())
                .studentName(studentName.trim())
                .studentIdCode(e.getStudent().getStudentId())
                .title(e.getTitle())
                .description(e.getDescription())
                .emergencyType(e.getEmergencyType())
                .category(e.getCategory())
                .priority(e.getPriority())
                .status(e.getStatus())
                .latitude(e.getLatitude())
                .longitude(e.getLongitude())
                .locationAddress(e.getLocationAddress())
                .mapLink(e.getMapLink())
                .commentText(e.getCommentText())
                .dueDate(e.getDueDate())
                .createdTime(e.getCreatedTime() != null ? LocalDateTime.ofInstant(e.getCreatedTime().toInstant(), ZoneId.systemDefault()) : null)
                .attachmentCount(attachmentCount)
                .commentCount(0)
                .isOwner(isOwner)
                .build();
    }
}
