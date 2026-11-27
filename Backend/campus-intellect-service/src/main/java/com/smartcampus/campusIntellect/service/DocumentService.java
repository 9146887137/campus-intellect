package com.smartcampus.campusIntellect.service;

import java.util.List;

import com.smartcampus.campusIntellect.dto.DocumentRequestDto;
import com.smartcampus.campusIntellect.dto.DocumentApprovalRequestDto;
import com.smartcampus.campusIntellect.dto.DocumentResponseDto;

public interface DocumentService {
    DocumentResponseDto create(DocumentRequestDto request);
    DocumentResponseDto findById(Long id);
    DocumentResponseDto findByUniqueId(String uniqueId);
    List<DocumentResponseDto> findAllByStudentId(Long studentId);
    List<DocumentResponseDto> findAllByInstitutionId(Long institutionId);
    List<DocumentResponseDto> findAllByDepartmentId(Long departmentId);
    List<DocumentResponseDto> findAllByDepartmentIdAndStatus(Long departmentId, String status);
    List<DocumentResponseDto> findAllByStatus(String status, Long institutionId);
    DocumentResponseDto approve(DocumentApprovalRequestDto request);
    DocumentResponseDto reject(DocumentApprovalRequestDto request);
    DocumentResponseDto markAsGenerated(Long documentId);
    DocumentResponseDto markAsIssued(Long documentId);
}
