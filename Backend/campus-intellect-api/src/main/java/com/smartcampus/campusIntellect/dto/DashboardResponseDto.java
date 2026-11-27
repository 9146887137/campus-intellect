package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.util.List;

@Data
public class DashboardResponseDto {
    private InstitutionResponseDto institute;
    private DashboardStatsDto stats;
    private List<DepartmentStatsDto> departmentStats;
    private List<StudentDistributionDto> studentDistribution;
    private List<TeacherDistributionDto> teacherDistribution;
    private List<PerformanceDataDto> performanceData;
    private List<TopperDto> toppers;
}
