package com.smartcampus.campusIntellect.controller;

import java.util.List;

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

import com.smartcampus.campusIntellect.dto.CreateTeacherGroupRequest;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherGroupResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherListResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/teacher-group")
public interface TeacherGroupController {

    @PostMapping(path = "/create")
    ResponseEntity<ResponseDto<TeacherGroupResponseDto>> createGroup(
        @RequestBody @Valid @NotNull(message = "Request cannot be null") CreateTeacherGroupRequest request
    );

    @GetMapping(path = "/teachers")
    ResponseEntity<ResponseDto<List<TeacherListResponseDto>>> getAllTeachers(
        @RequestParam @NotNull(message = "Institution ID is required") Long institutionId
    );

    @GetMapping(path = "/all/{institutionId}")
    ResponseEntity<ResponseDto<List<TeacherGroupResponseDto>>> getAllGroups(
        @PathVariable @NotNull(message = "Institution ID is required") Long institutionId
    );

    @GetMapping(path = "/{id}")
    ResponseEntity<ResponseDto<TeacherGroupResponseDto>> getById(
        @PathVariable @NotNull(message = "Group ID is required") Long id
    );

    @PutMapping(path = "/update/{id}")
    ResponseEntity<ResponseDto<TeacherGroupResponseDto>> updateGroup(
        @PathVariable @NotNull(message = "Group ID is required") Long id,
        @RequestBody @Valid @NotNull(message = "Request cannot be null") CreateTeacherGroupRequest request
    );

    @DeleteMapping(path = "/delete/{id}")
    ResponseEntity<ResponseDto<Void>> deleteGroup(
        @PathVariable @NotNull(message = "Group ID is required") Long id
    );
}

