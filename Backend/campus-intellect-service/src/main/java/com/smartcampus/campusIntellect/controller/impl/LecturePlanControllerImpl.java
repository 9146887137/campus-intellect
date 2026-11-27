package com.smartcampus.campusIntellect.controller.impl;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.LecturePlanController;
import com.smartcampus.campusIntellect.dto.LecturePlanRequestDto;
import com.smartcampus.campusIntellect.dto.LecturePlanResponseDto;
import com.smartcampus.campusIntellect.dto.LectureSubtaskDto;
import com.smartcampus.campusIntellect.dto.LectureSubtaskGenerateRequestDto;
import com.smartcampus.campusIntellect.dto.LectureTeacherResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.LecturePlanService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;

@RestController
public class LecturePlanControllerImpl implements LecturePlanController {

    @Autowired
    private LecturePlanService lecturePlanService;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @Override
    public ResponseEntity<ResponseDto<LecturePlanResponseDto>> create(LecturePlanRequestDto request) {
        try {
            LecturePlanResponseDto dto = lecturePlanService.create(request);
            return ResponseEntity.ok(new ResponseDto<>(dto, HttpStatus.OK.value(), "Lecture plan created"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<LecturePlanResponseDto>> getById(Long id) {
        try {
            return ResponseEntity.ok(
                    new ResponseDto<>(lecturePlanService.getById(id), HttpStatus.OK.value(), "OK"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<LecturePlanResponseDto>>> getCalendar(
            Long institutionId,
            LocalDate startDate,
            LocalDate endDate,
            Long classInfoId) {
        try {
            List<LecturePlanResponseDto> list = lecturePlanService.getCalendarForInstitution(institutionId, startDate,
                    endDate, classInfoId);
            return ResponseEntity.ok(new ResponseDto<>(list, HttpStatus.OK.value(), "OK"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<LecturePlanResponseDto>>> getMyAssignments(
            LocalDate startDate,
            LocalDate endDate,
            Long classInfoId) {
        try {
            Long userId = securityContextUtils.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ResponseDto<>(null, HttpStatus.UNAUTHORIZED.value(), "Not authenticated"));
            }
            List<LecturePlanResponseDto> list = lecturePlanService.getMyAssignments(userId, startDate, endDate,
                    classInfoId);
            return ResponseEntity.ok(new ResponseDto<>(list, HttpStatus.OK.value(), "OK"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<LecturePlanResponseDto>> teacherResponse(Long id,
            LectureTeacherResponseDto dto) {
        try {
            Long userId = securityContextUtils.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ResponseDto<>(null, HttpStatus.UNAUTHORIZED.value(), "Not authenticated"));
            }
            LecturePlanResponseDto out = lecturePlanService.applyTeacherResponse(id, userId, dto);
            return ResponseEntity.ok(new ResponseDto<>(out, HttpStatus.OK.value(), "Response recorded"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<LectureSubtaskDto>>> generateSubtasks(
            LectureSubtaskGenerateRequestDto request) {
        try {
            List<LectureSubtaskDto> list = lecturePlanService.generateSubtasks(request);
            return ResponseEntity.ok(new ResponseDto<>(list, HttpStatus.OK.value(), "OK"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
