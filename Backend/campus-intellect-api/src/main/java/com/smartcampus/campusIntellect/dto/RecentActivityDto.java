package com.smartcampus.campusIntellect.dto;

import java.util.Date;

import com.smartcampus.campusIntellect.enums.ActivityDashboardType;
import com.smartcampus.campusIntellect.enums.RecentActivityType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecentActivityDto {
    private Long id;
    private RecentActivityType activityType;
    private ActivityDashboardType dashboardType;
    private String title;
    private String description;
    private Long entityId;
    private String entityType;
    private String referenceId;
    private String actorName;
    private String actorInitials;
    private Date createdTime;
    private String createdTimeFormatted;
}
