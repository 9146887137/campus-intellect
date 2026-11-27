package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.TeacherGroupController;
import com.smartcampus.campusIntellect.dto.CreateTeacherGroupRequest;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherGroupResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherListResponseDto;
import com.smartcampus.campusIntellect.service.TeacherGroupService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController("teacherGroupController")
public class TeacherGroupControllerImpl implements TeacherGroupController {

    private static final Logger log = LoggerFactory.getLogger(TeacherGroupControllerImpl.class);

    @Autowired
    private TeacherGroupService teacherGroupService;

    @Override
    public ResponseEntity<ResponseDto<TeacherGroupResponseDto>> createGroup(
            @RequestBody @Valid @NotNull(message = "Request cannot be null") CreateTeacherGroupRequest request) {
        try {
            TeacherGroupResponseDto response = teacherGroupService.createGroup(request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Teacher group created successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<TeacherListResponseDto>>> getAllTeachers(
            @RequestParam @NotNull(message = "Institution ID is required") Long institutionId) {
        try {
            List<TeacherListResponseDto> teachers = teacherGroupService.getAllTeachers(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(teachers, HttpStatus.OK.value(), "Teachers retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<TeacherGroupResponseDto>>> getAllGroups(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId) {
        try {
            List<TeacherGroupResponseDto> groups = teacherGroupService.getAllGroups(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(groups, HttpStatus.OK.value(), "Teacher groups retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<TeacherGroupResponseDto>> getById(
            @PathVariable @NotNull(message = "Group ID is required") Long id) {
        try {
            TeacherGroupResponseDto group = teacherGroupService.getById(id);
            return ResponseEntity.ok(new ResponseDto<>(group, HttpStatus.OK.value(), "Teacher group retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<TeacherGroupResponseDto>> updateGroup(
            @PathVariable @NotNull(message = "Group ID is required") Long id,
            @RequestBody @Valid @NotNull(message = "Request cannot be null") CreateTeacherGroupRequest request) {
        try {
            TeacherGroupResponseDto group = teacherGroupService.updateGroup(id, request);
            return ResponseEntity.ok(new ResponseDto<>(group, HttpStatus.OK.value(), "Teacher group updated successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> deleteGroup(
            @PathVariable @NotNull(message = "Group ID is required") Long id) {
        try {
            teacherGroupService.deleteGroup(id);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Teacher group deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}

