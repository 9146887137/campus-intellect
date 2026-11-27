package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.dto.DocumentVerificationDashboardDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/document-verification-dashboard")
public interface DocumentVerificationDashboardController {
    
    @GetMapping("/{institutionId}")
    ResponseEntity<ResponseDto<DocumentVerificationDashboardDto>> getDocumentVerificationDashboard(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId);
}
