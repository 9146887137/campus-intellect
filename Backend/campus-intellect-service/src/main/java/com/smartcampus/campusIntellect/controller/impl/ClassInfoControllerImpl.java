package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.ClassInfoController;
import com.smartcampus.campusIntellect.dto.ClassInfoRequestDto;
import com.smartcampus.campusIntellect.dto.ClassInfoResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.ClassInfoService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController("classInfoController")
public class ClassInfoControllerImpl implements ClassInfoController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ClassInfoControllerImpl.class);

    @Autowired
    private ClassInfoService classInfoService;

    @Override
    public ResponseEntity<ResponseDto<List<ClassInfoResponseDto>>> findAllByInstitutionId(
            @PathVariable("institutionId") @NotNull(message = "Institution ID is required") Long institutionId) {
        log.info("Inside @class ClassInfoControllerImpl @method: findAllByInstitutionId");
        try {
            List<ClassInfoResponseDto> classes = classInfoService.findAllByInstitutionId(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(classes, HttpStatus.OK.value(), "Classes retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving classes: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<ClassInfoResponseDto>>> findAllByDepartmentId(
            @PathVariable("departmentId") @NotNull(message = "Department ID is required") Long departmentId) {
        log.info("Inside @class ClassInfoControllerImpl @method: findAllByDepartmentId");
        try {
            List<ClassInfoResponseDto> classes = classInfoService.findAllByDepartmentId(departmentId);
            return ResponseEntity.ok(new ResponseDto<>(classes, HttpStatus.OK.value(), "Classes retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving classes: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<ClassInfoResponseDto>> create(@RequestBody @Valid @NotNull ClassInfoRequestDto request) {
        log.info("Inside @class ClassInfoControllerImpl @method: create");
        try {
            ClassInfoResponseDto response = classInfoService.create(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ResponseDto<>(response, HttpStatus.CREATED.value(), "Class created successfully"));
        } catch (Exception e) {
            log.error("Error creating class: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<ClassInfoResponseDto>> update(@PathVariable @NotNull Long id, 
            @RequestBody @Valid @NotNull ClassInfoRequestDto request) {
        log.info("Inside @class ClassInfoControllerImpl @method: update");
        try {
            ClassInfoResponseDto response = classInfoService.update(id, request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Class updated successfully"));
        } catch (Exception e) {
            log.error("Error updating class: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<ClassInfoResponseDto>> findById(@PathVariable @NotNull Long id) {
        log.info("Inside @class ClassInfoControllerImpl @method: findById");
        try {
            ClassInfoResponseDto response = classInfoService.findById(id);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Class retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving class: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> delete(@PathVariable @NotNull Long id) {
        log.info("Inside @class ClassInfoControllerImpl @method: delete");
        try {
            classInfoService.delete(id);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Class deleted successfully"));
        } catch (Exception e) {
            log.error("Error deleting class: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
