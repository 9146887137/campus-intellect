package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.util.List;

@Data
public class AdmissionDashboardDto {
    // Overall Statistics
    private Long totalRegistrations;
    private Long pendingAdmissions;
    private Long inProgressAdmissions;
    private Long completedAdmissions;
    private Long rejectedAdmissions;
    
    // Pie Chart Data
    private AdmissionStatusChartDto statusChart;
    
    // Progress Student List
    private List<StudentProgressDto> inProgressStudents;
    
    // Recent Activity
    private List<AdmissionActivityDto> recentActivities;
    
    // Department-wise breakdown
    private List<DepartmentAdmissionStatsDto> departmentStats;
    
    // Time-based trends
    private List<AdmissionTrendDto> weeklyTrends;
    private List<AdmissionTrendDto> monthlyTrends;
}
