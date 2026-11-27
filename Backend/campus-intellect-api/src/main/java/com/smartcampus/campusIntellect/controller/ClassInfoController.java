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
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.ClassInfoResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/class")
public interface ClassInfoController {

    @PostMapping("/create")
    ResponseEntity<ResponseDto<ClassInfoResponseDto>> create(
        @RequestBody @Valid @NotNull com.smartcampus.campusIntellect.dto.ClassInfoRequestDto request);

    @PutMapping("/update/{id}")
    ResponseEntity<ResponseDto<ClassInfoResponseDto>> update(
        @PathVariable @NotNull Long id,
        @RequestBody @Valid @NotNull com.smartcampus.campusIntellect.dto.ClassInfoRequestDto request);

    @GetMapping("/{id}")
    ResponseEntity<ResponseDto<ClassInfoResponseDto>> findById(
        @PathVariable @NotNull Long id);

    @GetMapping("/institution/{institutionId}")
    ResponseEntity<ResponseDto<List<ClassInfoResponseDto>>> findAllByInstitutionId(
        @PathVariable("institutionId") @NotNull(message = "Institution ID is required") Long institutionId
    );

    @GetMapping("/department/{departmentId}")
    ResponseEntity<ResponseDto<List<ClassInfoResponseDto>>> findAllByDepartmentId(
        @PathVariable("departmentId") @NotNull(message = "Department ID is required") Long departmentId
    );

    @DeleteMapping("/{id}")
    ResponseEntity<ResponseDto<Void>> delete(@PathVariable @NotNull Long id);
}
