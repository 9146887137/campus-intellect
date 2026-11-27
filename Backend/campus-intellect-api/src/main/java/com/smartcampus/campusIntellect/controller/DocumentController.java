package com.smartcampus.campusIntellect.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.smartcampus.campusIntellect.dto.DocumentRequestDto;
import com.smartcampus.campusIntellect.dto.DocumentApprovalRequestDto;
import com.smartcampus.campusIntellect.dto.DocumentResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@RestController
@RequestMapping("/document")
public interface DocumentController {
    
    @PostMapping("/create")
    ResponseEntity<ResponseDto<DocumentResponseDto>> create(@RequestBody @Valid @NotNull DocumentRequestDto request);
    
    @GetMapping("/{id}")
    ResponseEntity<ResponseDto<DocumentResponseDto>> findById(@PathVariable("id") Long id);
    
    @GetMapping("/uniqueId/{uniqueId}")
    ResponseEntity<ResponseDto<DocumentResponseDto>> findByUniqueId(@PathVariable("uniqueId") String uniqueId);
    
    @GetMapping("/student/{studentId}")
    ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByStudentId(@PathVariable("studentId") Long studentId);
    
    @GetMapping("/institution/{institutionId}")
    ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByInstitutionId(@PathVariable("institutionId") Long institutionId);
    
    @GetMapping("/department/{departmentId}")
    ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByDepartmentId(@PathVariable("departmentId") Long departmentId);
    
    @GetMapping("/department/{departmentId}/status/{status}")
    ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByDepartmentIdAndStatus(
            @PathVariable("departmentId") Long departmentId,
            @PathVariable("status") String status);
    
    @GetMapping("/status/{status}/institution/{institutionId}")
    ResponseEntity<ResponseDto<List<DocumentResponseDto>>> findAllByStatus(@PathVariable("status") String status, 
                                                                           @PathVariable("institutionId") Long institutionId);
    
    @PostMapping("/approve")
    ResponseEntity<ResponseDto<DocumentResponseDto>> approve(@RequestBody @Valid @NotNull DocumentApprovalRequestDto request);
    
    @PostMapping("/reject")
    ResponseEntity<ResponseDto<DocumentResponseDto>> reject(@RequestBody @Valid @NotNull DocumentApprovalRequestDto request);
    
    @PostMapping("/generate/{id}")
    ResponseEntity<ResponseDto<DocumentResponseDto>> markAsGenerated(@PathVariable("id") Long id);
    
    @PostMapping("/issue/{id}")
    ResponseEntity<ResponseDto<DocumentResponseDto>> markAsIssued(@PathVariable("id") Long id);
}
