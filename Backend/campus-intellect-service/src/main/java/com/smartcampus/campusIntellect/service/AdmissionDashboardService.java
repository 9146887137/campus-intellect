package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.AdmissionDashboardDto;

public interface AdmissionDashboardService {
    /**
     * Get admission department dashboard data
     */
    AdmissionDashboardDto getAdmissionDashboard(Long institutionId);
}
