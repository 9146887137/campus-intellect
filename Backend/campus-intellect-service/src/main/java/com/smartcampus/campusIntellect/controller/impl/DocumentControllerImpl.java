package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import com.smartcampus.campusIntellect.controller.DocumentController;
import com.smartcampus.campusIntellect.dto.DocumentRequestDto;
import com.smartcampus.campusIntellect.dto.DocumentApprovalRequestDto;
import com.smartcampus.campusIntellect.dto.DocumentResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.DocumentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController("documentController")
public class DocumentControllerImpl implements DocumentController {

    @Autowired
    private DocumentService documentService;

    @Override
    public ResponseEntity<ResponseDto<DocumentResponseDto>> create(@Valid @NotNull DocumentRequestDto request) {
        DocumentResponseDto document = documentService.create(request);
        ResponseDto<DocumentResponseDto> responseDto = new ResponseDto<>(document, 200, "Document request created successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<DocumentResponseDto>> findById(@PathVariable("id") Long id) {
        DocumentResponseDto document = documentService.findById(id);
        ResponseDto<DocumentResponseDto> responseDto = new ResponseDto<>(document, 200, "Document retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<DocumentResponseDto>> findByUniqueId(@PathVariable("uniqueId") String uniqueId) {
        DocumentResponseDto document = documentService.findByUniqueId(uniqueId);
        ResponseDto<DocumentResponseDto> responseDto = new ResponseDto<>(document, 200, "Document retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByStudentId(@PathVariable("studentId") Long studentId) {
        List<DocumentResponseDto> documents = documentService.findAllByStudentId(studentId);
        ResponseDto<List<DocumentResponseDto>> responseDto = new ResponseDto<>(documents, 200, "Documents retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByInstitutionId(@PathVariable("institutionId") Long institutionId) {
        List<DocumentResponseDto> documents = documentService.findAllByInstitutionId(institutionId);
        ResponseDto<List<DocumentResponseDto>> responseDto = new ResponseDto<>(documents, 200, "Documents retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByDepartmentId(@PathVariable("departmentId") Long departmentId) {
        List<DocumentResponseDto> documents = documentService.findAllByDepartmentId(departmentId);
        ResponseDto<List<DocumentResponseDto>> responseDto = new ResponseDto<>(documents, 200, "Documents retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByDepartmentIdAndStatus(
            @PathVariable("departmentId") Long departmentId,
            @PathVariable("status") String status) {
        List<DocumentResponseDto> documents = documentService.findAllByDepartmentIdAndStatus(departmentId, status);
        ResponseDto<List<DocumentResponseDto>> responseDto = new ResponseDto<>(documents, 200, "Documents retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByStatus(@PathVariable("status") String status, 
                                                                                   @PathVariable("institutionId") Long institutionId) {
        List<DocumentResponseDto> documents = documentService.findAllByStatus(status, institutionId);
        ResponseDto<List<DocumentResponseDto>> responseDto = new ResponseDto<>(documents, 200, "Documents retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<DocumentResponseDto>> approve(@Valid @NotNull DocumentApprovalRequestDto request) {
        DocumentResponseDto document = documentService.approve(request);
        ResponseDto<DocumentResponseDto> responseDto = new ResponseDto<>(document, 200, "Document approved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<DocumentResponseDto>> reject(@Valid @NotNull DocumentApprovalRequestDto request) {
        DocumentResponseDto document = documentService.reject(request);
        ResponseDto<DocumentResponseDto> responseDto = new ResponseDto<>(document, 200, "Document rejected successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<DocumentResponseDto>> markAsGenerated(@PathVariable("id") Long id) {
        DocumentResponseDto document = documentService.markAsGenerated(id);
        ResponseDto<DocumentResponseDto> responseDto = new ResponseDto<>(document, 200, "Document marked as generated");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<DocumentResponseDto>> markAsIssued(@PathVariable("id") Long id) {
        DocumentResponseDto document = documentService.markAsIssued(id);
        ResponseDto<DocumentResponseDto> responseDto = new ResponseDto<>(document, 200, "Document marked as issued");
        return ResponseEntity.ok(responseDto);
    }

}
