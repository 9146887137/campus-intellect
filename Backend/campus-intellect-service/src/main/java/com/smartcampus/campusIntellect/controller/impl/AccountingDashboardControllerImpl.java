package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.AccountingDashboardController;
import com.smartcampus.campusIntellect.dto.AccountingDashboardDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.AccountingDashboardService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController("accountingDashboardController")
public class AccountingDashboardControllerImpl implements AccountingDashboardController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AccountingDashboardControllerImpl.class);

    
    private final AccountingDashboardService accountingDashboardService;

    public AccountingDashboardControllerImpl(AccountingDashboardService accountingDashboardService) {
        this.accountingDashboardService = accountingDashboardService;
    }

    @Override
    public ResponseEntity<ResponseDto<AccountingDashboardDto>> getAccountingDashboard(
            @PathVariable("institutionId") Long institutionId) {
        log.info("Inside @class AccountingDashboardControllerImpl @method: getAccountingDashboard with institutionId: {}", institutionId);
        AccountingDashboardDto response = accountingDashboardService.getAccountingDashboard(institutionId);
        return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                "Accounting dashboard data retrieved successfully"));
    }
}
