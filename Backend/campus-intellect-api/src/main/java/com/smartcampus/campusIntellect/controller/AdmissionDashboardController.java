package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.dto.AdmissionDashboardDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/admission-dashboard")
public interface AdmissionDashboardController {
    
    @GetMapping("/{institutionId}")
    ResponseEntity<ResponseDto<AdmissionDashboardDto>> getAdmissionDashboard(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId);
}
