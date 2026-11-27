package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.dto.DashboardResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentDistributionDto;
import com.smartcampus.campusIntellect.dto.TeacherDistributionDto;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/dashboard")
public interface DashboardController {

    @GetMapping("/{institutionId}")
    ResponseEntity<ResponseDto<DashboardResponseDto>> getDashboardData(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId);

    @GetMapping("/student-distribution/{institutionId}")
    ResponseEntity<ResponseDto<List<StudentDistributionDto>>> getStudentDistributionByDepartment(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId);

    @GetMapping("/teacher-distribution/{institutionId}")
    ResponseEntity<ResponseDto<List<TeacherDistributionDto>>> getTeacherDistributionByDepartment(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId);
}
