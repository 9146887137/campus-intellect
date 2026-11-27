package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.AccountingDashboardDto;

public interface AccountingDashboardService {
    /**
     * Get accounting department dashboard data
     */
    AccountingDashboardDto getAccountingDashboard(Long institutionId);
}
