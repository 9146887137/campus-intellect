package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.DashboardResponseDto;
import com.smartcampus.campusIntellect.dto.StudentDistributionDto;
import com.smartcampus.campusIntellect.dto.TeacherDistributionDto;

import java.util.List;

public interface DashboardService {
    DashboardResponseDto getDashboardData(Long institutionId);
    List<StudentDistributionDto> getStudentDistributionByDepartment(Long institutionId);
    List<TeacherDistributionDto> getTeacherDistributionByDepartment(Long institutionId);
}
