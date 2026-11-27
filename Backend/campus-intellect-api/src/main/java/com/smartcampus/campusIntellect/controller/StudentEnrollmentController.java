package com.smartcampus.campusIntellect.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.DocumentDetailsDto;
import com.smartcampus.campusIntellect.dto.EducationDetailsDto;
import com.smartcampus.campusIntellect.dto.FeesDetailsDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentEnrollmentResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/student-enrollment")
public interface StudentEnrollmentController {
    
    /**
     * Save academic/education details for a student
     */
    @PostMapping(path = "/academic-details/{studentId}")
    ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> saveAcademicDetails(
        @PathVariable @NotNull Long studentId,
        @RequestBody @Valid List<EducationDetailsDto> educationDetails
    );
    
    /**
     * Save document details for a student
     */
    @PostMapping(path = "/document-details/{studentId}")
    ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> saveDocumentDetails(
        @PathVariable @NotNull Long studentId,
        @RequestBody @Valid List<DocumentDetailsDto> documentDetails
    );
    
    /**
     * Save fees details for a student (with payment mode)
     */
    @PostMapping(path = "/fees-details/{studentId}")
    ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> saveFeesDetails(
        @PathVariable @NotNull Long studentId,
        @RequestBody @Valid List<FeesDetailsDto> feesDetails
    );
    
    /**
     * Get enrollment progress for a student
     */
    @GetMapping(path = "/progress/{studentId}")
    ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> getEnrollmentProgress(
        @PathVariable @NotNull Long studentId
    );
    
    /**
     * Complete student enrollment
     */
    @PutMapping(path = "/complete/{studentId}")
    ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> completeEnrollment(
        @PathVariable @NotNull Long studentId
    );
    
    /**
     * Get all in-progress enrollments for an institution (for admission department)
     */
    @GetMapping(path = "/in-progress/{institutionId}")
    ResponseEntity<ResponseDto<List<StudentEnrollmentResponseDto>>> getInProgressEnrollments(
        @PathVariable @NotNull Long institutionId
    );
    
    /**
     * Get the next incomplete stage for a student (for resuming enrollment)
     */
    @GetMapping(path = "/next-stage/{studentId}")
    ResponseEntity<ResponseDto<String>> getNextIncompleteStage(
        @PathVariable @NotNull Long studentId
    );
}
