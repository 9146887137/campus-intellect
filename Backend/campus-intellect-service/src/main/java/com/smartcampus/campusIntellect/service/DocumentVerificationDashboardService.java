package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.DocumentVerificationDashboardDto;

public interface DocumentVerificationDashboardService {
    /**
     * Get document verification department dashboard data
     */
    DocumentVerificationDashboardDto getDocumentVerificationDashboard(Long institutionId);
}
