package com.smartcampus.campusIntellect.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.LecturePlanRequestDto;
import com.smartcampus.campusIntellect.dto.LecturePlanResponseDto;
import com.smartcampus.campusIntellect.dto.LectureSubtaskDto;
import com.smartcampus.campusIntellect.dto.LectureSubtaskGenerateRequestDto;
import com.smartcampus.campusIntellect.dto.LectureTeacherResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/lecture-plan")
public interface LecturePlanController {

    @PostMapping("/create")
    ResponseEntity<ResponseDto<LecturePlanResponseDto>> create(@RequestBody @Valid LecturePlanRequestDto request);

    @GetMapping("/{id}")
    ResponseEntity<ResponseDto<LecturePlanResponseDto>> getById(@PathVariable @NotNull Long id);

    @GetMapping("/calendar")
    ResponseEntity<ResponseDto<List<LecturePlanResponseDto>>> getCalendar(
            @RequestParam @NotNull Long institutionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long classInfoId);

    @GetMapping("/my-assignments")
    ResponseEntity<ResponseDto<List<LecturePlanResponseDto>>> getMyAssignments(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long classInfoId);

    @PostMapping("/{id}/teacher-response")
    ResponseEntity<ResponseDto<LecturePlanResponseDto>> teacherResponse(
            @PathVariable @NotNull Long id,
            @RequestBody @Valid LectureTeacherResponseDto dto);

    @PostMapping("/generate-subtasks")
    ResponseEntity<ResponseDto<List<LectureSubtaskDto>>> generateSubtasks(
            @RequestBody @Valid LectureSubtaskGenerateRequestDto request);
}
