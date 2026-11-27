package com.smartcampus.campusIntellect.service;

import java.util.List;

import com.smartcampus.campusIntellect.dto.RecentActivityDto;
import com.smartcampus.campusIntellect.enums.ActivityDashboardType;

public interface RecentActivityService {

    /**
     * Get recent activities for the last 7 days, optionally filtered by dashboard type.
     */
    List<RecentActivityDto> getRecentActivities(Long institutionId, ActivityDashboardType dashboardType);

    /**
     * Create an activity record (used by admission, fees, document services).
     */
    void createActivity(Long institutionId, ActivityDashboardType dashboardType,
                        com.smartcampus.campusIntellect.enums.RecentActivityType activityType,
                        String title, String description,
                        Long entityId, String entityType, String referenceId);
}
