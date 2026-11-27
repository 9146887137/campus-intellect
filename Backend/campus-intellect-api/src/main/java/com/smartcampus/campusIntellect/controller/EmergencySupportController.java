package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.dto.EmergencySupportRequestDto;
import com.smartcampus.campusIntellect.dto.EmergencySupportResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/emergency-support")
public interface EmergencySupportController {

    @PostMapping("/create")
    ResponseEntity<ResponseDto<EmergencySupportResponseDto>> create(
            @Valid @RequestBody @NotNull EmergencySupportRequestDto request);

    @GetMapping("/institution/{institutionId}")
    ResponseEntity<ResponseDto<List<EmergencySupportResponseDto>>> getAllByInstitutionId(
            @PathVariable("institutionId") @NotNull Long institutionId,
            @RequestParam(required = false) String category);

    @GetMapping("/student/{studentId}")
    ResponseEntity<ResponseDto<List<EmergencySupportResponseDto>>> getAllByStudentId(
            @PathVariable("studentId") @NotNull Long studentId);

    @GetMapping("/{id}")
    ResponseEntity<ResponseDto<EmergencySupportResponseDto>> getById(
            @PathVariable("id") @NotNull Long id);

    @PatchMapping("/{id}/status")
    ResponseEntity<ResponseDto<EmergencySupportResponseDto>> updateStatus(
            @PathVariable("id") @NotNull Long id,
            @RequestParam @NotNull String status);

    @PostMapping("/{id}/status")
    ResponseEntity<ResponseDto<EmergencySupportResponseDto>> updateStatusPost(
            @PathVariable("id") @NotNull Long id,
            @RequestParam @NotNull String status);
}
