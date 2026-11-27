package com.smartcampus.campusIntellect.service.impl;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.dto.RecentActivityDto;
import com.smartcampus.campusIntellect.enums.ActivityDashboardType;
import com.smartcampus.campusIntellect.enums.RecentActivityType;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.RecentActivity;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.RecentActivityRepository;
import com.smartcampus.campusIntellect.service.RecentActivityService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;

@Service
public class RecentActivityServiceImpl implements RecentActivityService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RecentActivityServiceImpl.class);
    private static final int DAYS_BACK = 7;

    @Autowired
    private RecentActivityRepository recentActivityRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @Override
    @Transactional(readOnly = true)
    public List<RecentActivityDto> getRecentActivities(Long institutionId, ActivityDashboardType dashboardType) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -DAYS_BACK);
        Date since = cal.getTime();

        List<RecentActivity> activities;
        if (dashboardType != null) {
            activities = recentActivityRepository.findByInstitutionAndDashboardAndSince(institutionId, dashboardType, since);
        } else {
            activities = recentActivityRepository.findByInstitutionAndSince(institutionId, since);
        }

        return activities.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void createActivity(Long institutionId, ActivityDashboardType dashboardType,
                              RecentActivityType activityType, String title, String description,
                              Long entityId, String entityType, String referenceId) {
        try {
            Institution institution = institutionRepository.findByLongId(institutionId)
                    .orElseThrow(() -> new BusinessException("Institution not found: " + institutionId));

            String actorName = securityContextUtils.getCurrentUserDisplayName();
            if (actorName == null || actorName.isBlank()) {
                actorName = securityContextUtils.getCurrentUsername();
            }
            if (actorName == null) {
                actorName = "System";
            }

            RecentActivity activity = new RecentActivity();
            activity.setInstitution(institution);
            activity.setActivityType(activityType);
            activity.setDashboardType(dashboardType);
            activity.setTitle(title);
            activity.setDescription(description);
            activity.setEntityId(entityId);
            activity.setEntityType(entityType);
            activity.setReferenceId(referenceId);
            activity.setActorName(actorName);

            recentActivityRepository.save(activity);
            log.debug("Created recent activity: {} - {}", activityType, title);
        } catch (Exception e) {
            log.warn("Failed to create recent activity (non-blocking): {}", e.getMessage());
        }
    }

    private RecentActivityDto mapToDto(RecentActivity ra) {
        String initials = "?";
        if (ra.getActorName() != null && !ra.getActorName().isBlank()) {
            String[] parts = ra.getActorName().trim().split("\\s+");
            if (parts.length >= 2) {
                initials = String.valueOf(parts[0].charAt(0)) + parts[1].charAt(0);
            } else if (parts[0].length() >= 2) {
                initials = parts[0].substring(0, 2);
            } else {
                initials = parts[0];
            }
            initials = initials.toUpperCase();
        }

        return RecentActivityDto.builder()
                .id(ra.getId())
                .activityType(ra.getActivityType())
                .dashboardType(ra.getDashboardType())
                .title(ra.getTitle())
                .description(ra.getDescription())
                .entityId(ra.getEntityId())
                .entityType(ra.getEntityType())
                .referenceId(ra.getReferenceId())
                .actorName(ra.getActorName())
                .actorInitials(initials)
                .createdTime(ra.getCreatedTime())
                .build();
    }
}
