package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.EmergencySupportRequestDto;
import com.smartcampus.campusIntellect.dto.EmergencySupportResponseDto;

import java.util.List;

public interface EmergencySupportService {

    EmergencySupportResponseDto create(EmergencySupportRequestDto request);

    List<EmergencySupportResponseDto> getAllByInstitutionId(Long institutionId, String category);

    List<EmergencySupportResponseDto> getAllByStudentId(Long studentId);

    EmergencySupportResponseDto getById(Long id);

    EmergencySupportResponseDto updateStatus(Long id, String status);
}
