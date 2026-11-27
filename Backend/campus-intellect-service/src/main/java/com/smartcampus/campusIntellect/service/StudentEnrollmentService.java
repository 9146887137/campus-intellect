package com.smartcampus.campusIntellect.service;

import java.util.List;

import com.smartcampus.campusIntellect.dto.DocumentDetailsDto;
import com.smartcampus.campusIntellect.dto.EducationDetailsDto;
import com.smartcampus.campusIntellect.dto.FeesDetailsDto;
import com.smartcampus.campusIntellect.dto.StudentEnrollmentResponseDto;

public interface StudentEnrollmentService {
    
    /**
     * Save academic/education details for a student
     */
    StudentEnrollmentResponseDto saveAcademicDetails(Long studentId, List<EducationDetailsDto> educationDetails);
    
    /**
     * Save document details for a student
     */
    StudentEnrollmentResponseDto saveDocumentDetails(Long studentId, List<DocumentDetailsDto> documentDetails);
    
    /**
     * Save fees details for a student (with payment mode)
     */
    StudentEnrollmentResponseDto saveFeesDetails(Long studentId, List<FeesDetailsDto> feesDetails);
    
    /**
     * Get enrollment progress for a student
     */
    StudentEnrollmentResponseDto getEnrollmentProgress(Long studentId);
    
    /**
     * Complete student enrollment (mark as completed)
     */
    StudentEnrollmentResponseDto completeEnrollment(Long studentId);
    
    /**
     * Get all in-progress enrollments for an institution (for admission department)
     */
    List<StudentEnrollmentResponseDto> getInProgressEnrollments(Long institutionId);
    
    /**
     * Get the next incomplete stage for a student (for resuming enrollment)
     * Returns: "PERSONAL_DETAILS", "ACADEMIC_DETAILS", "DOCUMENT_DETAILS", "FEES_DETAILS", or "COMPLETED"
     */
    String getNextIncompleteStage(Long studentId);
}
