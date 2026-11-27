package com.smartcampus.campusIntellect.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherResponseDto;
import com.smartcampus.campusIntellect.model.Teacher;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/teacher")
public interface TeacherController {

    @PostMapping(path = "/create")
    ResponseEntity<ResponseDto<TeacherResponseDto>> create(@RequestBody @Valid @NotNull(message = "teacher cannot be null") Teacher teacher);

    @GetMapping(path = "/institution/{institutionId}")
    ResponseEntity<ResponseDto<List<Teacher>>> findAllByInstitutionId(
        @PathVariable("institutionId") @NotNull(message = "institutionId cannot be null") Long institutionId);

    @GetMapping("/available-for-department")
    ResponseEntity<ResponseDto<List<Teacher>>> findAvailableForDepartmentAssignment(
        @RequestParam("institutionId") Long institutionId,
        @RequestParam(value = "departmentId", required = false) Long departmentId);

    @PostMapping("/search")
    ResponseEntity<ResponseDto<List<Teacher>>> search(
        @RequestBody(required = false) java.util.Map<String, Object> filter,
        @org.springframework.web.bind.annotation.RequestParam(value = "orderBy", required = false) String orderBy,
        @org.springframework.web.bind.annotation.RequestParam(value = "orderType", required = false, defaultValue = "asc") String orderType,
        @org.springframework.web.bind.annotation.RequestParam(value = "offset", required = false, defaultValue = "0") Integer offset,
        @org.springframework.web.bind.annotation.RequestParam(value = "limit", required = false, defaultValue = "20") Integer limit
    );

}
