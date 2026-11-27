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

import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.SubjectRequestDto;
import com.smartcampus.campusIntellect.dto.SubjectResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/subject")
public interface SubjectController {
    
    @PostMapping("/create")
    ResponseEntity<ResponseDto<SubjectResponseDto>> create(
        @RequestBody @Valid @NotNull SubjectRequestDto request);
    
    @PutMapping("/update/{id}")
    ResponseEntity<ResponseDto<SubjectResponseDto>> update(
        @PathVariable @NotNull Long id,
        @RequestBody @Valid @NotNull SubjectRequestDto request);
    
    @GetMapping("/{id}")
    ResponseEntity<ResponseDto<SubjectResponseDto>> findById(
        @PathVariable @NotNull Long id);
    
    @GetMapping("/class/{classId}")
    ResponseEntity<ResponseDto<List<SubjectResponseDto>>> findAllByClassId(
        @PathVariable @NotNull Long classId);
    
    @DeleteMapping("/{id}")
    ResponseEntity<ResponseDto<Void>> delete(@PathVariable @NotNull Long id);
}
