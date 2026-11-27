package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.RecentActivityController;
import com.smartcampus.campusIntellect.dto.RecentActivityDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.enums.ActivityDashboardType;
import com.smartcampus.campusIntellect.service.RecentActivityService;

@RestController("recentActivityController")
public class RecentActivityControllerImpl implements RecentActivityController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RecentActivityControllerImpl.class);

    @Autowired
    private RecentActivityService recentActivityService;

    @Override
    public ResponseEntity<ResponseDto<List<RecentActivityDto>>> getRecentActivities(Long institutionId, ActivityDashboardType dashboardType) {
        log.info("getRecentActivities institutionId={} dashboardType={}", institutionId, dashboardType);
        List<RecentActivityDto> activities = recentActivityService.getRecentActivities(institutionId, dashboardType);
        return ResponseEntity.ok(new ResponseDto<>(activities, HttpStatus.OK.value(), "Recent activities retrieved successfully"));
    }
}
