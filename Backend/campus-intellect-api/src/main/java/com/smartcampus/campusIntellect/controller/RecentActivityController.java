package com.smartcampus.campusIntellect.controller;

import java.util.List;

import com.smartcampus.campusIntellect.dto.RecentActivityDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.enums.ActivityDashboardType;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/recent-activity")
public interface RecentActivityController {

    @GetMapping("/{institutionId}")
    ResponseEntity<ResponseDto<List<RecentActivityDto>>> getRecentActivities(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId,
            @RequestParam(required = false) ActivityDashboardType dashboardType);
}
