package com.smartcampus.campusIntellect.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.smartcampus.campusIntellect.dto.DocumentDetailsDto;
import com.smartcampus.campusIntellect.dto.EducationDetailsDto;
import com.smartcampus.campusIntellect.dto.FeesDetailsDto;
import com.smartcampus.campusIntellect.dto.StudentEnrollmentResponseDto;
import com.smartcampus.campusIntellect.enums.PaymentStatus;
import com.smartcampus.campusIntellect.enums.RegistrationStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.StudentDocument;
import com.smartcampus.campusIntellect.model.StudentEducation;
import com.smartcampus.campusIntellect.model.StudentFees;
import com.smartcampus.campusIntellect.enums.ActivityDashboardType;
import com.smartcampus.campusIntellect.enums.RecentActivityType;
import com.smartcampus.campusIntellect.repository.StudentDocumentRepository;
import com.smartcampus.campusIntellect.repository.StudentEducationRepository;
import com.smartcampus.campusIntellect.repository.StudentFeesRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.service.RecentActivityService;
import com.smartcampus.campusIntellect.service.StudentEnrollmentService;

@Service
public class StudentEnrollmentServiceImpl implements StudentEnrollmentService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StudentEnrollmentServiceImpl.class);

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private StudentEducationRepository studentEducationRepository;

    @Autowired
    private StudentDocumentRepository studentDocumentRepository;

    @Autowired
    private StudentFeesRepository studentFeesRepository;

    @Autowired
    private RecentActivityService recentActivityService;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public StudentEnrollmentResponseDto saveAcademicDetails(Long studentId, List<EducationDetailsDto> educationDetails) {
        log.info("Saving academic details for student ID: {}", studentId);
        
        // Verify student exists
        if (!studentRepository.existsById(studentId)) {
            throw new BusinessException("Student not found with id: " + studentId);
        }

        // Delete existing education records explicitly (avoid lazy loading issues)
        List<StudentEducation> existingEducations = studentEducationRepository.findAllByStudentId(studentId);
        if (existingEducations != null && !existingEducations.isEmpty()) {
            for (StudentEducation edu : existingEducations) {
                studentEducationRepository.delete(edu);
            }
            studentEducationRepository.flush();
        }

        // Get student reference once (outside loop to avoid shared collection issues)
        Student studentRef = entityManager.getReference(Student.class, studentId);

        // Save new education records
        if (educationDetails != null && !educationDetails.isEmpty()) {
            for (EducationDetailsDto eduDto : educationDetails) {
                // Validate required fields
                if (eduDto.getEducationType() == null) {
                    throw new BusinessException("Education type is required");
                }
                if (eduDto.getBoardUniversity() == null || eduDto.getBoardUniversity().trim().isEmpty()) {
                    throw new BusinessException("Board/University name is required");
                }
                if (eduDto.getInstitutionName() == null || eduDto.getInstitutionName().trim().isEmpty()) {
                    throw new BusinessException("Institution name is required");
                }
                
                StudentEducation education = new StudentEducation();
                education.setStudent(studentRef);
                education.setEducationType(eduDto.getEducationType());
                education.setBoardUniversity(eduDto.getBoardUniversity().trim());
                education.setInstitutionName(eduDto.getInstitutionName().trim());
                education.setPassingYear(eduDto.getPassingYear());
                education.setPercentage(eduDto.getPercentage());
                education.setCgpa(eduDto.getCgpa());
                education.setMarksObtained(eduDto.getMarksObtained());
                education.setTotalMarks(eduDto.getTotalMarks());
                education.setRollNumber(eduDto.getRollNumber());
                education.setCertificateNumber(eduDto.getCertificateNumber());
                education.setSubjects(eduDto.getSubjects());
                education.setRemarks(eduDto.getRemarks());
                
                studentEducationRepository.save(education);
            }
            // Flush to persist all education records
            studentEducationRepository.flush();
        }

        // Clear persistence context to avoid shared collection reference issues
        entityManager.clear();

        // Update student completion flag using JPQL (avoid loading entity with collections)
        entityManager.createQuery(
            "UPDATE Student s SET s.educationDetailsComplete = true WHERE s.id = :studentId"
        ).setParameter("studentId", studentId).executeUpdate();
        entityManager.flush();
        
        // Get student for response (after clear and flush, this will be a fresh entity)
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));
        
        log.info("Successfully saved academic details for student ID: {}", studentId);
        return mapToEnrollmentResponse(student);
    }

    @Override
    @Transactional
    public StudentEnrollmentResponseDto saveDocumentDetails(Long studentId, List<DocumentDetailsDto> documentDetails) {
        log.info("Saving document details for student ID: {}", studentId);
        
        // Verify student exists
        if (!studentRepository.existsById(studentId)) {
            throw new BusinessException("Student not found with id: " + studentId);
        }

        // Delete existing document records explicitly (avoid lazy loading issues)
        List<StudentDocument> existingDocuments = studentDocumentRepository.findAllByStudentId(studentId);
        if (existingDocuments != null && !existingDocuments.isEmpty()) {
            for (StudentDocument doc : existingDocuments) {
                studentDocumentRepository.delete(doc);
            }
            studentDocumentRepository.flush();
        }

        // Get student reference once (outside loop to avoid shared collection issues)
        Student studentRef = entityManager.getReference(Student.class, studentId);

        // Save new document records
        if (documentDetails != null && !documentDetails.isEmpty()) {
            for (DocumentDetailsDto docDto : documentDetails) {
                if (docDto.getFilePath() != null && !docDto.getFilePath().trim().isEmpty()) {
                    StudentDocument document = new StudentDocument();
                    document.setStudent(studentRef);
                    document.setDocumentType(docDto.getDocumentType());
                    document.setDocumentName(docDto.getDocumentName());
                    document.setFilePath(docDto.getFilePath().trim());
                    document.setFileSize(docDto.getFileSize());
                    document.setMimeType(docDto.getMimeType());
                    document.setOriginalFileName(docDto.getOriginalFileName());
                    document.setRemarks(docDto.getRemarks());
                    document.setExpiryDate(docDto.getExpiryDate());
                    document.setIsVerified(false);
                    
                    studentDocumentRepository.save(document);
                }
            }
            // Flush to persist all document records
            studentDocumentRepository.flush();
        }

        // Clear persistence context to avoid shared collection reference issues
        entityManager.clear();

        // Update student completion flag using JPQL (avoid loading entity with collections)
        entityManager.createQuery(
            "UPDATE Student s SET s.documentDetailsComplete = true WHERE s.id = :studentId"
        ).setParameter("studentId", studentId).executeUpdate();
        entityManager.flush();
        
        // Get student for response (after clear and flush, this will be a fresh entity)
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));
        
        log.info("Successfully saved document details for student ID: {}", studentId);
        return mapToEnrollmentResponse(student);
    }

    @Override
    @Transactional
    public StudentEnrollmentResponseDto saveFeesDetails(Long studentId, List<FeesDetailsDto> feesDetails) {
        log.info("Saving fees details for student ID: {}", studentId);
        
        // Verify student exists
        if (!studentRepository.existsById(studentId)) {
            throw new BusinessException("Student not found with id: " + studentId);
        }

        // Delete existing fees records explicitly (avoid lazy loading issues)
        List<StudentFees> existingFees = studentFeesRepository.findAllByStudentId(studentId);
        if (existingFees != null && !existingFees.isEmpty()) {
            for (StudentFees fee : existingFees) {
                studentFeesRepository.delete(fee);
            }
            studentFeesRepository.flush();
        }

        // Get student reference once (outside loop to avoid shared collection issues)
        Student studentRef = entityManager.getReference(Student.class, studentId);

        // Save new fees records
        if (feesDetails != null && !feesDetails.isEmpty()) {
            for (FeesDetailsDto feeDto : feesDetails) {
                StudentFees fee = new StudentFees();
                fee.setStudent(studentRef);
                fee.setFeeType(feeDto.getFeeType());
                fee.setFeeName(feeDto.getFeeName());
                fee.setAmount(feeDto.getAmount());
                fee.setDiscountAmount(feeDto.getDiscountAmount() != null ? feeDto.getDiscountAmount() : BigDecimal.ZERO);
                fee.setDiscountPercentage(feeDto.getDiscountPercentage());
                fee.setFinalAmount(feeDto.getFinalAmount());
                fee.setPaymentStatus(feeDto.getPaymentStatus() != null ? feeDto.getPaymentStatus() : PaymentStatus.PENDING);
                fee.setPaidAmount(feeDto.getPaidAmount() != null ? feeDto.getPaidAmount() : BigDecimal.ZERO);
                fee.setDueAmount(feeDto.getDueAmount());
                fee.setDueDate(feeDto.getDueDate());
                fee.setPaymentDate(feeDto.getPaymentDate());
                fee.setPaymentMode(feeDto.getPaymentMode()); // Payment mode (CASH, CHEQUE, ONLINE, UPI, CARD, BANK_TRANSFER)
                fee.setTransactionId(feeDto.getTransactionId());
                fee.setReceiptNumber(feeDto.getReceiptNumber());
                fee.setAcademicYear(feeDto.getAcademicYear());
                fee.setSemester(feeDto.getSemester());
                fee.setRemarks(feeDto.getRemarks());
                fee.setIsRefundable(feeDto.getIsRefundable() != null ? feeDto.getIsRefundable() : false);
                
                studentFeesRepository.save(fee);
            }
            // Flush to persist all fees records
            studentFeesRepository.flush();
        }

        // Clear persistence context to avoid shared collection reference issues
        entityManager.clear();

        // Update student completion flag using JPQL (avoid loading entity with collections)
        entityManager.createQuery(
            "UPDATE Student s SET s.feesDetailsComplete = true WHERE s.id = :studentId"
        ).setParameter("studentId", studentId).executeUpdate();
        entityManager.flush();
        
        // Get student for response (after clear and flush, this will be a fresh entity)
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));
        
        log.info("Successfully saved fees details for student ID: {}", studentId);
        return mapToEnrollmentResponse(student);
    }

    @Override
    public StudentEnrollmentResponseDto getEnrollmentProgress(Long studentId) {
        log.info("Getting enrollment progress for student ID: {}", studentId);
        
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));
        
        return mapToEnrollmentResponse(student);
    }

    @Override
    @Transactional
    public StudentEnrollmentResponseDto completeEnrollment(Long studentId) {
        log.info("Completing enrollment for student ID: {}", studentId);
        
        // Verify student exists
        if (!studentRepository.existsById(studentId)) {
            throw new BusinessException("Student not found with id: " + studentId);
        }

        // Clear persistence context to avoid shared collection reference issues
        entityManager.clear();

        // Update all completion flags and registration status using JPQL (avoid loading entity with collections)
        entityManager.createQuery(
            "UPDATE Student s SET " +
            "s.personalDetailsComplete = true, " +
            "s.educationDetailsComplete = true, " +
            "s.documentDetailsComplete = true, " +
            "s.feesDetailsComplete = true, " +
            "s.registrationStatus = :status, " +
            "s.registrationCompletionDate = :completionDate " +
            "WHERE s.id = :studentId"
        )
        .setParameter("status", RegistrationStatus.COMPLETED)
        .setParameter("completionDate", LocalDate.now())
        .setParameter("studentId", studentId)
        .executeUpdate();
        
        entityManager.flush();
        
        // Get student for response (after clear and flush, this will be a fresh entity)
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));

        // Create recent activity for registration status change
        if (student.getInstitution() != null && student.getInstitution().getId() != null) {
            String studentName = ((student.getFirstName() != null ? student.getFirstName() : "") + " " + (student.getLastName() != null ? student.getLastName() : "")).trim();
            recentActivityService.createActivity(
                    student.getInstitution().getId(),
                    ActivityDashboardType.ADMISSION,
                    RecentActivityType.ADMISSION_STATUS_CHANGE,
                    "Registration Status Updated",
                    "Student '" + studentName + "' registration status changed from In Progress to Completed.",
                    student.getId(),
                    "STUDENT",
                    student.getStudentId()
            );
        }
        
        log.info("Successfully completed enrollment for student ID: {}", studentId);
        return mapToEnrollmentResponse(student);
    }

    @Override
    public List<StudentEnrollmentResponseDto> getInProgressEnrollments(Long institutionId) {
        log.info("Getting in-progress enrollments for institution ID: {}", institutionId);
        
        List<Student> students = studentRepository.findAllByInstitutionId(institutionId);
        return students.stream()
                .filter(s -> s.getRegistrationStatus() == RegistrationStatus.IN_PROGRESS)
                .map(this::mapToEnrollmentResponse)
                .collect(Collectors.toList());
    }

    @Override
    public String getNextIncompleteStage(Long studentId) {
        log.info("Getting next incomplete stage for student ID: {}", studentId);
        
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));
        
        // Determine next incomplete stage
        if (!Boolean.TRUE.equals(student.getPersonalDetailsComplete())) {
            return "PERSONAL_DETAILS";
        } else if (!Boolean.TRUE.equals(student.getEducationDetailsComplete())) {
            return "ACADEMIC_DETAILS";
        } else if (!Boolean.TRUE.equals(student.getDocumentDetailsComplete())) {
            return "DOCUMENT_DETAILS";
        } else if (!Boolean.TRUE.equals(student.getFeesDetailsComplete())) {
            return "FEES_DETAILS";
        } else {
            return "COMPLETED";
        }
    }

    private StudentEnrollmentResponseDto mapToEnrollmentResponse(Student student) {
        StudentEnrollmentResponseDto dto = new StudentEnrollmentResponseDto();
        dto.setStudentId(student.getId());
        dto.setStudentUniqueId(student.getUniqueId());
        dto.setStudentCode(student.getStudentId());
        dto.setRegistrationStatus(student.getRegistrationStatus());
        dto.setRegistrationDate(student.getRegistrationDate());
        dto.setRegistrationExpiryDate(student.getRegistrationExpiryDate());
        
        dto.setPersonalDetailsComplete(student.getPersonalDetailsComplete());
        dto.setEducationDetailsComplete(student.getEducationDetailsComplete());
        dto.setDocumentDetailsComplete(student.getDocumentDetailsComplete());
        dto.setFeesDetailsComplete(student.getFeesDetailsComplete());
        
        // Calculate completed steps
        int completedSteps = 0;
        if (Boolean.TRUE.equals(student.getPersonalDetailsComplete())) completedSteps++;
        if (Boolean.TRUE.equals(student.getEducationDetailsComplete())) completedSteps++;
        if (Boolean.TRUE.equals(student.getDocumentDetailsComplete())) completedSteps++;
        if (Boolean.TRUE.equals(student.getFeesDetailsComplete())) completedSteps++;
        
        dto.setCompletedSteps(completedSteps);
        dto.setTotalSteps(4);
        
        // Map education details
        if (student.getEducations() != null && !student.getEducations().isEmpty()) {
            List<EducationDetailsDto> educationList = student.getEducations().stream().map(edu -> {
                EducationDetailsDto eduDto = new EducationDetailsDto();
                eduDto.setId(edu.getId());
                eduDto.setEducationType(edu.getEducationType());
                eduDto.setBoardUniversity(edu.getBoardUniversity());
                eduDto.setInstitutionName(edu.getInstitutionName());
                eduDto.setPassingYear(edu.getPassingYear());
                eduDto.setPercentage(edu.getPercentage());
                eduDto.setCgpa(edu.getCgpa());
                eduDto.setMarksObtained(edu.getMarksObtained());
                eduDto.setTotalMarks(edu.getTotalMarks());
                eduDto.setRollNumber(edu.getRollNumber());
                eduDto.setCertificateNumber(edu.getCertificateNumber());
                eduDto.setSubjects(edu.getSubjects());
                eduDto.setRemarks(edu.getRemarks());
                return eduDto;
            }).collect(Collectors.toList());
            dto.setEducationDetails(educationList);
        }
        
        // Map document details (use repository to avoid Hibernate shared-reference on collections)
        List<StudentDocument> studentDocuments = studentDocumentRepository.findAllByStudentId(student.getId());
        if (!studentDocuments.isEmpty()) {
            List<DocumentDetailsDto> documentList = studentDocuments.stream().map(doc -> {
                DocumentDetailsDto docDto = new DocumentDetailsDto();
                docDto.setId(doc.getId());
                docDto.setDocumentType(doc.getDocumentType());
                docDto.setDocumentName(doc.getDocumentName());
                docDto.setFilePath(doc.getFilePath());
                docDto.setFileSize(doc.getFileSize());
                docDto.setMimeType(doc.getMimeType());
                docDto.setOriginalFileName(doc.getOriginalFileName());
                docDto.setRemarks(doc.getRemarks());
                docDto.setExpiryDate(doc.getExpiryDate());
                return docDto;
            }).collect(Collectors.toList());
            dto.setDocumentDetails(documentList);
        }
        
        // Map fees details
        if (student.getFees() != null && !student.getFees().isEmpty()) {
            List<FeesDetailsDto> feesList = student.getFees().stream().map(fee -> {
                FeesDetailsDto feeDto = new FeesDetailsDto();
                feeDto.setId(fee.getId());
                feeDto.setFeeType(fee.getFeeType());
                feeDto.setFeeName(fee.getFeeName());
                feeDto.setAmount(fee.getAmount());
                feeDto.setDiscountAmount(fee.getDiscountAmount());
                feeDto.setDiscountPercentage(fee.getDiscountPercentage());
                feeDto.setFinalAmount(fee.getFinalAmount());
                feeDto.setPaymentStatus(fee.getPaymentStatus());
                feeDto.setPaidAmount(fee.getPaidAmount());
                feeDto.setDueAmount(fee.getDueAmount());
                feeDto.setDueDate(fee.getDueDate());
                feeDto.setPaymentDate(fee.getPaymentDate());
                feeDto.setPaymentMode(fee.getPaymentMode()); // Payment mode included
                feeDto.setTransactionId(fee.getTransactionId());
                feeDto.setReceiptNumber(fee.getReceiptNumber());
                feeDto.setAcademicYear(fee.getAcademicYear());
                feeDto.setSemester(fee.getSemester());
                feeDto.setRemarks(fee.getRemarks());
                feeDto.setIsRefundable(fee.getIsRefundable());
                return feeDto;
            }).collect(Collectors.toList());
            dto.setFeesDetails(feesList);
        }
        
        return dto;
    }
}
