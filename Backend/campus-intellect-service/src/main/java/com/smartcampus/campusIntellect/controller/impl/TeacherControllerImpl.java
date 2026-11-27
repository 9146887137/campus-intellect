package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.smartcampus.campusIntellect.controller.TeacherController;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherResponseDto;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.service.TeacherService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController("teacherController")
public class TeacherControllerImpl implements TeacherController {

    private final static String INSIDE_CLASS_METHOD = "Inside @class TeacherControllerImpl @method:{}";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(TeacherControllerImpl.class);

    @Autowired
    private TeacherService teacherService;

    @Override
    public ResponseEntity<ResponseDto<TeacherResponseDto>> create(@Valid @NotNull(message = "teacher cannot be null") @RequestBody Teacher teacher) {
        log.info(INSIDE_CLASS_METHOD, "create");
        TeacherResponseDto dbTeacher = (TeacherResponseDto) teacherService.create(teacher,Boolean.FALSE);
        ResponseDto<TeacherResponseDto> responseDto = new ResponseDto<>(dbTeacher, 200, "Teacher created successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<Teacher>>> findAllByInstitutionId(
            @PathVariable("institutionId") @NotNull(message = "institutionId cannot be null") Long institutionId) {
        log.info(INSIDE_CLASS_METHOD, "findAllByInstitutionId");
        List<Teacher> teacherResponseDtoList = teacherService.findAllByInstitutionId(institutionId);
        log.debug("inside @TeacherControllerImpl teacherlist:{}",teacherResponseDtoList);
        ResponseDto<List<Teacher>> responseDto = new ResponseDto<>(teacherResponseDtoList, 200, "Teachers retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<Teacher>>> findAvailableForDepartmentAssignment(
            @RequestParam("institutionId") Long institutionId,
            @RequestParam(value = "departmentId", required = false) Long departmentId) {
        log.info(INSIDE_CLASS_METHOD, "findAvailableForDepartmentAssignment");
        List<Teacher> teachers = teacherService.findAvailableForDepartmentAssignment(institutionId, departmentId);
        ResponseDto<List<Teacher>> responseDto = new ResponseDto<>(teachers, 200, "Available teachers retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<Teacher>>> search(Map<String, Object> filter, String orderBy, String orderType,
            Integer offset, Integer limit) {
        log.info(INSIDE_CLASS_METHOD, "search");
        boolean asc = !"desc".equalsIgnoreCase(orderType);
        int safeOffset = (offset != null) ? offset : 0;
        int safeLimit = (limit != null) ? limit : 20;

        List<Teacher> teachers = teacherService.search(filter, orderBy, safeOffset, safeLimit);
        ResponseDto<List<Teacher>> responseDto = new ResponseDto<>(teachers, 200, "Teachers retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }
}

