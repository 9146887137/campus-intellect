package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.StudentEnrollmentController;
import com.smartcampus.campusIntellect.dto.DocumentDetailsDto;
import com.smartcampus.campusIntellect.dto.EducationDetailsDto;
import com.smartcampus.campusIntellect.dto.FeesDetailsDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentEnrollmentResponseDto;
import com.smartcampus.campusIntellect.service.StudentEnrollmentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController("studentEnrollmentController")
public class StudentEnrollmentControllerImpl implements StudentEnrollmentController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StudentEnrollmentControllerImpl.class);

    @Autowired
    private StudentEnrollmentService enrollmentService;

    @Override
    public ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> saveAcademicDetails(
            @PathVariable("studentId") @NotNull Long studentId,
            @RequestBody @Valid List<EducationDetailsDto> educationDetails) {
        log.info("Inside @class StudentEnrollmentControllerImpl @method: saveAcademicDetails");
        StudentEnrollmentResponseDto response = enrollmentService.saveAcademicDetails(studentId, educationDetails);
        return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                "Academic details saved successfully"));
    }

    @Override
    public ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> saveDocumentDetails(
            @PathVariable("studentId") @NotNull Long studentId,
            @RequestBody @Valid List<DocumentDetailsDto> documentDetails) {
        log.info("Inside @class StudentEnrollmentControllerImpl @method: saveDocumentDetails");
        try {
            StudentEnrollmentResponseDto response = enrollmentService.saveDocumentDetails(studentId, documentDetails);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                    "Document details saved successfully"));
        } catch (Exception e) {
            log.error("Error saving document details: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> saveFeesDetails(
            @PathVariable("studentId") @NotNull Long studentId,
            @RequestBody @Valid List<FeesDetailsDto> feesDetails) {
        log.info("Inside @class StudentEnrollmentControllerImpl @method: saveFeesDetails");
        try {
            StudentEnrollmentResponseDto response = enrollmentService.saveFeesDetails(studentId, feesDetails);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                    "Fees details saved successfully"));
        } catch (Exception e) {
            log.error("Error saving fees details: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> getEnrollmentProgress(
            @PathVariable("studentId") @NotNull Long studentId) {
        log.info("Inside @class StudentEnrollmentControllerImpl @method: getEnrollmentProgress");
        try {
            StudentEnrollmentResponseDto response = enrollmentService.getEnrollmentProgress(studentId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                    "Enrollment progress retrieved successfully"));
        } catch (Exception e) {
            log.error("Error getting enrollment progress: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentEnrollmentResponseDto>> completeEnrollment(
            @PathVariable("studentId") @NotNull Long studentId) {
        log.info("Inside @class StudentEnrollmentControllerImpl @method: completeEnrollment");
        try {
            StudentEnrollmentResponseDto response = enrollmentService.completeEnrollment(studentId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                    "Enrollment completed successfully"));
        } catch (Exception e) {
            log.error("Error completing enrollment: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentEnrollmentResponseDto>>> getInProgressEnrollments(
            @PathVariable("institutionId") @NotNull Long institutionId) {
        log.info("Inside @class StudentEnrollmentControllerImpl @method: getInProgressEnrollments");
        try {
            List<StudentEnrollmentResponseDto> response = enrollmentService.getInProgressEnrollments(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                    "In-progress enrollments retrieved successfully"));
        } catch (Exception e) {
            log.error("Error getting in-progress enrollments: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<String>> getNextIncompleteStage(
            @PathVariable("studentId") @NotNull Long studentId) {
        log.info("Inside @class StudentEnrollmentControllerImpl @method: getNextIncompleteStage");
        try {
            String nextStage = enrollmentService.getNextIncompleteStage(studentId);
            return ResponseEntity.ok(new ResponseDto<>(nextStage, HttpStatus.OK.value(), 
                    "Next incomplete stage retrieved successfully"));
        } catch (Exception e) {
            log.error("Error getting next incomplete stage: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
