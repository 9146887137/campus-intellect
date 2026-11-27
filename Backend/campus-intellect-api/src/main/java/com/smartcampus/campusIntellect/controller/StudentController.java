package com.smartcampus.campusIntellect.controller;

import java.util.List;
import java.util.Map;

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

import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentRequestDto;
import com.smartcampus.campusIntellect.dto.StudentResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/student")
public interface StudentController {

    @PostMapping(path = "/create")
    ResponseEntity<ResponseDto<StudentResponseDto>> create(@RequestBody @Valid @NotNull StudentRequestDto request);

    @PutMapping(path = "/update/{id}")
    ResponseEntity<ResponseDto<StudentResponseDto>> update(
        @PathVariable @NotNull Long id,
        @RequestBody @Valid @NotNull StudentRequestDto request
    );

    @GetMapping(path = "/{id}")
    ResponseEntity<ResponseDto<StudentResponseDto>> findById(@PathVariable @NotNull Long id);

    @GetMapping(path = "/me")
    ResponseEntity<ResponseDto<StudentResponseDto>> findCurrentStudent();

    @GetMapping(path = "/uniqueId")
    ResponseEntity<ResponseDto<StudentResponseDto>> findByUniqueId(@RequestParam @NotNull String uniqueId);

    @GetMapping(path = "/all")
    ResponseEntity<ResponseDto<List<StudentResponseDto>>> findAll();

    @GetMapping(path = "/institution/{institutionId}")
    ResponseEntity<ResponseDto<List<StudentResponseDto>>> findAllByInstitutionId(@PathVariable @NotNull Long institutionId);

    @GetMapping(path = "/class/{classId}")
    ResponseEntity<ResponseDto<List<StudentResponseDto>>> findAllByClassId(@PathVariable @NotNull Long classId);

    @GetMapping(path = "/institution/{institutionId}/department/{departmentId}")
    ResponseEntity<ResponseDto<List<StudentResponseDto>>> findAllByInstitutionIdAndDepartmentId(
        @PathVariable @NotNull Long institutionId,
        @PathVariable @NotNull Long departmentId
    );

    @PostMapping(path = "/search")
    ResponseEntity<ResponseDto<List<StudentResponseDto>>> search(
        @RequestBody Map<String, Object> filter,
        @RequestParam(required = false) String orderBy,
        @RequestParam(defaultValue = "0") int offset,
        @RequestParam(defaultValue = "100") int limit
    );

    @DeleteMapping(path = "/{id}")
    ResponseEntity<ResponseDto<Void>> deleteById(@PathVariable @NotNull Long id);
}
