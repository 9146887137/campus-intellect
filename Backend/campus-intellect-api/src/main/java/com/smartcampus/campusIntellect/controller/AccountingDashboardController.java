package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.dto.AccountingDashboardDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/accounting-dashboard")
public interface AccountingDashboardController {
    
    @GetMapping("/{institutionId}")
    ResponseEntity<ResponseDto<AccountingDashboardDto>> getAccountingDashboard(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId);
}
