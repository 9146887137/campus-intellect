package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.DashboardController;
import com.smartcampus.campusIntellect.dto.DashboardResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentDistributionDto;
import com.smartcampus.campusIntellect.dto.TeacherDistributionDto;
import com.smartcampus.campusIntellect.service.DashboardService;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController("dashboardController")
public class DashboardControllerImpl implements DashboardController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DashboardControllerImpl.class);

    @Autowired
    private DashboardService dashboardService;

    @Override
    public ResponseEntity<ResponseDto<DashboardResponseDto>> getDashboardData(
            @PathVariable("institutionId") @NotNull(message = "Institution ID is required") Long institutionId) {
        log.info("Inside @class DashboardControllerImpl @method: getDashboardData with institutionId: {}", institutionId);
        try {
            DashboardResponseDto response = dashboardService.getDashboardData(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Dashboard data retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving dashboard data for institutionId {}: {}", institutionId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentDistributionDto>>> getStudentDistributionByDepartment(
            @PathVariable("institutionId") @NotNull(message = "Institution ID is required") Long institutionId) {
        log.info("Inside @class DashboardControllerImpl @method: getStudentDistributionByDepartment with institutionId: {}", institutionId);
        try {
            List<StudentDistributionDto> response = dashboardService.getStudentDistributionByDepartment(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Student distribution retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student distribution for institutionId {}: {}", institutionId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<TeacherDistributionDto>>> getTeacherDistributionByDepartment(
            @PathVariable("institutionId") @NotNull(message = "Institution ID is required") Long institutionId) {
        log.info("Inside @class DashboardControllerImpl @method: getTeacherDistributionByDepartment with institutionId: {}", institutionId);
        try {
            List<TeacherDistributionDto> response = dashboardService.getTeacherDistributionByDepartment(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Teacher distribution retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving teacher distribution for institutionId {}: {}", institutionId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
