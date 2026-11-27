package com.smartcampus.campusIntellect.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.dto.DocumentRequestDto;
import com.smartcampus.campusIntellect.dto.DocumentApprovalRequestDto;
import com.smartcampus.campusIntellect.dto.DocumentResponseDto;
import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.enums.DocumentStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Document;
import com.smartcampus.campusIntellect.model.Notification;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.DocumentRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.repository.UserRepository;
import com.smartcampus.campusIntellect.service.DocumentService;
import com.smartcampus.campusIntellect.service.NotificationService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;

@Service
public class DocumentServiceImpl implements DocumentService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DocumentServiceImpl.class);

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @Lazy
    @Autowired
    private DocumentServiceImpl self;

    @Override
    @Transactional
    public DocumentResponseDto create(DocumentRequestDto request) {
        log.info("Creating document request for student ID: {}", request.getStudentId());

        Student student = studentRepository.findById(request.getStudentId())
            .orElseThrow(() -> new BusinessException("Student not found with id: " + request.getStudentId()));

        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("User not authenticated");
        }

        // Students can only create requests for themselves
        if (currentUser.getRoles().contains(User.Role.STUDENT)) {
            Student currentStudent = studentRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new BusinessException("No student profile found for the logged-in user."));
            if (!currentStudent.getId().equals(request.getStudentId())) {
                throw new BusinessException("You can only request documents for yourself.");
            }
        }

        Document document = new Document();
        document.setUniqueId(UUID.randomUUID().toString());
        document.setStudent(student);
        document.setDocumentType(request.getDocumentType());
        document.setDocumentNumber(generateDocumentNumber(request.getDocumentType()));
        document.setStatus(DocumentStatus.PENDING);
        document.setRemarks(request.getRemarks());

        Document saved = documentRepository.save(document);
        log.info("Document request created with ID: {}", saved.getId());

        // Notify HOD when student submits request
        notifyHodNewDocumentRequest(saved);

        return mapToResponseDto(saved);
    }

    @Override
    @Transactional
    public DocumentResponseDto approve(DocumentApprovalRequestDto request) {
        log.info("Approving document ID: {}", request.getDocumentId());

        Document document = documentRepository.findById(request.getDocumentId())
            .orElseThrow(() -> new BusinessException("Document not found with id: " + request.getDocumentId()));

        if (document.getStatus() != DocumentStatus.PENDING) {
            throw new BusinessException("Document is not in PENDING status. Current status: " + document.getStatus());
        }

        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("User not authenticated");
        }

        // Find HOD - can be from request or current user
        Teacher hod = null;
        if (request.getHodId() != null) {
            hod = teacherRepository.findByLongId(request.getHodId())
                .orElseThrow(() -> new BusinessException("HOD not found with id: " + request.getHodId()));
        } else {
            hod = teacherRepository.findByEmail(currentUser.getEmail()).orElse(null);
            if (hod == null || hod.getType() != com.smartcampus.campusIntellect.enums.TeacherType.HOD) {
                throw new BusinessException("Current user is not a HOD or HOD ID must be provided");
            }
        }

        // Verify HOD has permission (same department as student)
        if (document.getStudent().getDepartment() != null && hod.getDepartment() != null) {
            if (!document.getStudent().getDepartment().getId().equals(hod.getDepartment().getId())) {
                throw new BusinessException("HOD does not have permission to approve documents for this department");
            }
        }

        // Use update query to avoid entity save (prevents User.roles shared collection error)
        LocalDateTime approvedAt = LocalDateTime.now();
        int updated = documentRepository.approveByHod(request.getDocumentId(), hod.getId(), request.getReason(), approvedAt);
        if (updated == 0) {
            throw new BusinessException("Document update failed");
        }
        log.info("Document approved by HOD: {}", hod.getId());

        // Initialize lazy fields needed for notifications (document will be detached in REQUIRES_NEW)
        if (document.getStudent().getInstitution() != null) document.getStudent().getInstitution().getId();

        // Run notifications in separate transaction - failures must not rollback approval
        self.runPostApproveNotifications(document);

        Document saved = documentRepository.findById(request.getDocumentId())
                .orElseThrow(() -> new BusinessException("Document not found"));
        return mapToResponseDto(saved);
    }

    @Override
    @Transactional
    public DocumentResponseDto reject(DocumentApprovalRequestDto request) {
        log.info("Rejecting document ID: {}", request.getDocumentId());

        Document document = documentRepository.findById(request.getDocumentId())
            .orElseThrow(() -> new BusinessException("Document not found with id: " + request.getDocumentId()));

        if (document.getStatus() != DocumentStatus.PENDING) {
            throw new BusinessException("Document is not in PENDING status. Current status: " + document.getStatus());
        }

        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("User not authenticated");
        }

        Teacher hod = null;
        if (request.getHodId() != null) {
            hod = teacherRepository.findByLongId(request.getHodId())
                .orElseThrow(() -> new BusinessException("HOD not found with id: " + request.getHodId()));
        } else {
            hod = teacherRepository.findByEmail(currentUser.getEmail()).orElse(null);
            if (hod == null || hod.getType() != com.smartcampus.campusIntellect.enums.TeacherType.HOD) {
                throw new BusinessException("Current user is not a HOD or HOD ID must be provided");
            }
        }

        if (document.getStudent().getDepartment() != null && hod.getDepartment() != null) {
            if (!document.getStudent().getDepartment().getId().equals(hod.getDepartment().getId())) {
                throw new BusinessException("HOD does not have permission to reject documents for this department");
            }
        }

        // Use update query to avoid entity save (prevents User.roles shared collection error)
        LocalDateTime approvedAt = LocalDateTime.now();
        int updated = documentRepository.rejectByHod(request.getDocumentId(), hod.getId(), request.getReason(), approvedAt);
        if (updated == 0) {
            throw new BusinessException("Document update failed");
        }
        log.info("Document rejected by HOD: {}", hod.getId());

        // Initialize lazy fields needed for notifications (document will be detached in REQUIRES_NEW)
        if (document.getStudent().getInstitution() != null) document.getStudent().getInstitution().getId();

        // Run notifications in separate transaction - failures must not rollback rejection
        self.runPostRejectNotifications(document);

        Document saved = documentRepository.findById(request.getDocumentId())
                .orElseThrow(() -> new BusinessException("Document not found"));
        return mapToResponseDto(saved);
    }

    @Override
    @Transactional
    public DocumentResponseDto markAsGenerated(Long documentId) {
        Document document = documentRepository.findById(documentId)
            .orElseThrow(() -> new BusinessException("Document not found with id: " + documentId));

        if (document.getStatus() != DocumentStatus.HOD_APPROVED) {
            throw new BusinessException("Document must be HOD_APPROVED before marking as generated");
        }

        // Use update query to avoid entity save (prevents User.roles / rollback-only error)
        LocalDateTime generatedAt = LocalDateTime.now();
        int updated = documentRepository.markAsGeneratedByUpdate(documentId, generatedAt);
        if (updated == 0) {
            throw new BusinessException("Document update failed");
        }

        // Initialize lazy fields for notifications (document will be detached in REQUIRES_NEW)
        if (document.getStudent().getInstitution() != null) document.getStudent().getInstitution().getId();
        if (document.getHod() != null) document.getHod().getId();

        // Run notifications in separate transaction - failures must not rollback publish
        self.runPostMarkAsGeneratedNotifications(document);

        Document saved = documentRepository.findById(documentId)
                .orElseThrow(() -> new BusinessException("Document not found"));
        return mapToResponseDto(saved);
    }

    @Override
    @Transactional
    public DocumentResponseDto markAsIssued(Long documentId) {
        Document document = documentRepository.findById(documentId)
            .orElseThrow(() -> new BusinessException("Document not found with id: " + documentId));

        if (document.getStatus() != DocumentStatus.GENERATED) {
            throw new BusinessException("Document must be GENERATED before marking as issued");
        }

        // Use update query to avoid entity save (prevents User.roles / rollback-only error)
        LocalDateTime issuedAt = LocalDateTime.now();
        int updated = documentRepository.markAsIssuedByUpdate(documentId, issuedAt);
        if (updated == 0) {
            throw new BusinessException("Document update failed");
        }

        Document saved = documentRepository.findById(documentId)
                .orElseThrow(() -> new BusinessException("Document not found"));
        return mapToResponseDto(saved);
    }

    @Override
    public DocumentResponseDto findById(Long id) {
        Document document = documentRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Document not found with id: " + id));
        return mapToResponseDto(document);
    }

    @Override
    public DocumentResponseDto findByUniqueId(String uniqueId) {
        Document document = documentRepository.findByUniqueId(uniqueId)
            .orElseThrow(() -> new BusinessException("Document not found with uniqueId: " + uniqueId));
        return mapToResponseDto(document);
    }

    @Override
    public List<DocumentResponseDto> findAllByStudentId(Long studentId) {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser != null && currentUser.getRoles().contains(User.Role.STUDENT)) {
            Student currentStudent = studentRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new BusinessException("No student profile found for the logged-in user."));
            studentId = currentStudent.getId();
        }
        return documentRepository.findAllByStudentId(studentId).stream()
            .map(this::mapToResponseDto)
            .collect(Collectors.toList());
    }

    @Override
    public List<DocumentResponseDto> findAllByInstitutionId(Long institutionId) {
        return documentRepository.findAllByInstitutionId(institutionId).stream()
            .map(this::mapToResponseDto)
            .collect(Collectors.toList());
    }

    @Override
    public List<DocumentResponseDto> findAllByDepartmentId(Long departmentId) {
        return documentRepository.findAllByDepartmentId(departmentId).stream()
            .map(this::mapToResponseDto)
            .collect(Collectors.toList());
    }

    @Override
    public List<DocumentResponseDto> findAllByDepartmentIdAndStatus(Long departmentId, String status) {
        DocumentStatus docStatus = DocumentStatus.valueOf(status);
        return documentRepository.findAllByDepartmentIdAndStatus(departmentId, docStatus).stream()
            .map(this::mapToResponseDto)
            .collect(Collectors.toList());
    }

    @Override
    public List<DocumentResponseDto> findAllByStatus(String status, Long institutionId) {
        DocumentStatus docStatus = DocumentStatus.valueOf(status);
        return documentRepository.findAllByStatusAndInstitutionId(docStatus, institutionId).stream()
            .map(this::mapToResponseDto)
            .collect(Collectors.toList());
    }

    private String generateDocumentNumber(String documentType) {
        return documentType + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private DocumentResponseDto mapToResponseDto(Document document) {
        DocumentResponseDto dto = new DocumentResponseDto();
        dto.setId(document.getId());
        dto.setUniqueId(document.getUniqueId());
        dto.setStudentId(document.getStudent().getId());
        dto.setStudentName(document.getStudent().getFirstName() + " " + document.getStudent().getLastName());
        dto.setStudentEmail(document.getStudent().getEmail());
        dto.setDocumentType(document.getDocumentType());
        dto.setDocumentNumber(document.getDocumentNumber());
        dto.setStatus(document.getStatus().name());
        dto.setRemarks(document.getRemarks());
        dto.setFilePath(document.getFilePath());
        dto.setFileName(document.getFileName());
        dto.setGeneratedAt(document.getGeneratedAt());
        dto.setIssuedAt(document.getIssuedAt());
        
        if (document.getHod() != null) {
            dto.setHodId(document.getHod().getId());
            dto.setHodName(document.getHod().getFirstName() + " " + document.getHod().getLastName());
        }
        dto.setHodApprovalReason(document.getHodApprovalReason());
        dto.setHodApprovedAt(document.getHodApprovedAt());
        
        if (document.getCreatedTime() != null) {
            dto.setCreatedTime(document.getCreatedTime().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime());
        }
        if (document.getModifiedTime() != null) {
            dto.setModifiedTime(document.getModifiedTime().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime());
        }
        
        return dto;
    }

    private void notifyHodNewDocumentRequest(Document document) {
        try {
            // Get department from student, or from class when student.department is null
            Department dept = document.getStudent().getDepartment();
            if (dept == null && document.getStudent().getClassInfo() != null) {
                dept = document.getStudent().getClassInfo().getDepartment();
            }
            if (dept == null) {
                log.warn("Document request {} skipped HOD notification: student has no department (and no class with department). Notifying institute admins.", document.getUniqueId());
                notifyInstituteAdminsNewDocumentRequest(document);
                return;
            }
            Teacher hod = dept.getHod();
            if (hod == null) {
                log.warn("Document request {} skipped HOD notification: department {} has no HOD assigned", document.getUniqueId(), dept.getName());
                notifyInstituteAdminsNewDocumentRequest(document);
                return;
            }
            Optional<Long> hodUserId = teacherRepository.findUserIdByTeacherId(hod.getId());
            if (hodUserId.isEmpty()) {
                log.warn("Document request {} skipped HOD in-app notification: HOD {} has no User linked. Notifying institute admins.", document.getUniqueId(), hod.getId());
                notifyInstituteAdminsNewDocumentRequest(document);
                return;
            }
            String studentName = trimName(document.getStudent().getFirstName(), document.getStudent().getLastName(), document.getStudent().getStudentId());
            NotificationRequestDto nr = new NotificationRequestDto();
            nr.setTitle("New Document Request");
            nr.setMessage(String.format("Student %s has requested a %s document. Please review and approve or reject.", studentName, document.getDocumentType()));
            nr.setType(Notification.NotificationType.HOD);
            nr.setUserId(hodUserId.get());
            nr.setInstitutionId(document.getStudent().getInstitution() != null ? document.getStudent().getInstitution().getId() : null);
            nr.setActionUrl("/documents/management");
            notificationService.create(nr);
            log.info("Notified HOD {} of new document request {}", hod.getId(), document.getUniqueId());
        } catch (Exception e) {
            log.warn("Failed to notify HOD of document request: {}", e.getMessage());
        }
    }

    private void notifyInstituteAdminsNewDocumentRequest(Document document) {
        try {
            Long institutionId = document.getStudent().getInstitution() != null ? document.getStudent().getInstitution().getId() : null;
            if (institutionId == null) return;
            List<Long> adminIds = userRepository.findInstitutionAdminIdsByInstitutionId(institutionId,
                    java.util.Arrays.asList(User.Role.INSTITUTION_ADMIN, User.Role.SUPER_ADMIN));
            if (adminIds.isEmpty()) return;
            String studentName = trimName(document.getStudent().getFirstName(), document.getStudent().getLastName(), document.getStudent().getStudentId());
            for (Long adminId : adminIds) {
                NotificationRequestDto nr = new NotificationRequestDto();
                nr.setTitle("New Document Request (HOD unavailable)");
                nr.setMessage(String.format("Student %s has requested a %s document. HOD not configured for department - please assign HOD or review.", studentName, document.getDocumentType()));
                nr.setType(Notification.NotificationType.HOD);
                nr.setUserId(adminId);
                nr.setInstitutionId(institutionId);
                nr.setActionUrl("/documents/management");
                notificationService.create(nr);
            }
            log.info("Notified {} institute admins of document request {} (HOD unavailable)", adminIds.size(), document.getUniqueId());
        } catch (Exception e) {
            log.warn("Failed to notify institute admins of document request: {}", e.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void runPostApproveNotifications(Document document) {
        try {
            notifyStudentDocumentStatus(document, true);
            notifyInstituteNewApprovedDocument(document);
        } catch (Exception e) {
            log.warn("Post-approve notifications failed (approval already committed): {}", e.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void runPostRejectNotifications(Document document) {
        try {
            notifyStudentDocumentStatus(document, false);
        } catch (Exception e) {
            log.warn("Post-reject notifications failed (rejection already committed): {}", e.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void runPostMarkAsGeneratedNotifications(Document document) {
        try {
            notifyDocumentPublished(document);
        } catch (Exception e) {
            log.warn("Post-publish notifications failed (publish already committed): {}", e.getMessage());
        }
    }

    private void notifyStudentDocumentStatus(Document document, boolean approved) {
        try {
            Optional<Long> userIdOpt = studentRepository.findUserIdByStudentId(document.getStudent().getId());
            if (userIdOpt.isEmpty()) return;
            Long userId = userIdOpt.get();
            String title = approved ? "Document Request Approved" : "Document Request Rejected";
            String message = approved
                    ? String.format("Your %s document request has been approved by HOD. It will be sent to the institution for publishing.", document.getDocumentType())
                    : String.format("Your %s document request has been rejected by HOD.", document.getDocumentType());
            NotificationRequestDto nr = new NotificationRequestDto();
            nr.setTitle(title);
            nr.setMessage(message);
            nr.setType(Notification.NotificationType.STUDENT);
            nr.setUserId(userId);
            nr.setInstitutionId(document.getStudent().getInstitution() != null ? document.getStudent().getInstitution().getId() : null);
            nr.setActionUrl("/documents/my-requests");
            notificationService.create(nr);
            log.info("Notified student {} of document {} status", userId, document.getUniqueId());
        } catch (Exception e) {
            log.warn("Failed to notify student of document status: {}", e.getMessage());
        }
    }

    private void notifyInstituteNewApprovedDocument(Document document) {
        try {
            if (document.getStudent().getInstitution() == null) return;
            Long institutionId = document.getStudent().getInstitution().getId();
            List<Long> adminIds = userRepository.findInstitutionAdminIdsByInstitutionId(institutionId,
                    java.util.Arrays.asList(User.Role.INSTITUTION_ADMIN, User.Role.SUPER_ADMIN));
            String studentName = trimName(document.getStudent().getFirstName(), document.getStudent().getLastName(), document.getStudent().getStudentId());
            for (Long adminId : adminIds) {
                NotificationRequestDto nr = new NotificationRequestDto();
                nr.setTitle("Document Request Approved by HOD");
                nr.setMessage(String.format("HOD has approved %s's request for %s. Please publish the document.", studentName, document.getDocumentType()));
                nr.setType(Notification.NotificationType.ADMIN);
                nr.setUserId(adminId);
                nr.setInstitutionId(institutionId);
                nr.setActionUrl("/documents/management");
                notificationService.create(nr);
            }
            log.info("Notified {} institute admins of approved document request", adminIds.size());
        } catch (Exception e) {
            log.warn("Failed to notify institute of approved document: {}", e.getMessage());
        }
    }

    private void notifyDocumentPublished(Document document) {
        try {
            Long institutionId = document.getStudent().getInstitution() != null ? document.getStudent().getInstitution().getId() : null;
            // Notify student - document ready for download
            Optional<Long> studentUserId = studentRepository.findUserIdByStudentId(document.getStudent().getId());
            if (studentUserId.isPresent()) {
                NotificationRequestDto nr = new NotificationRequestDto();
                nr.setTitle("Document Ready for Download");
                nr.setMessage("Document request process completed successfully. Download your document now.");
                nr.setType(Notification.NotificationType.STUDENT);
                nr.setUserId(studentUserId.get());
                nr.setInstitutionId(institutionId);
                nr.setActionUrl("/documents/my-requests");
                notificationService.create(nr);
            }
            // Notify HOD
            if (document.getHod() != null) {
                Optional<Long> hodUserId = teacherRepository.findUserIdByTeacherId(document.getHod().getId());
                if (hodUserId.isPresent()) {
                    String studentName = trimName(document.getStudent().getFirstName(), document.getStudent().getLastName(), document.getStudent().getStudentId());
                    NotificationRequestDto nr = new NotificationRequestDto();
                    nr.setTitle("Document Published");
                    nr.setMessage(String.format("The %s document for student %s has been published by the institution.", document.getDocumentType(), studentName));
                    nr.setType(Notification.NotificationType.HOD);
                    nr.setUserId(hodUserId.get());
                    nr.setInstitutionId(institutionId);
                    nr.setActionUrl("/documents/management");
                    notificationService.create(nr);
                }
            }
            log.info("Notified student and HOD of published document {}", document.getUniqueId());
        } catch (Exception e) {
            log.warn("Failed to notify document published: {}", e.getMessage());
        }
    }

    private String trimName(String firstName, String lastName, String fallback) {
        if (firstName != null || lastName != null) {
            String name = ((firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "")).trim();
            if (!name.isEmpty()) return name;
        }
        return fallback != null ? fallback : "Student";
    }
}
