package com.smartcampus.campusIntellect.service;

import java.util.List;
import com.smartcampus.campusIntellect.dto.AcademicYearRequestDto;
import com.smartcampus.campusIntellect.dto.AcademicYearResponseDto;

public interface AcademicYearService {
    AcademicYearResponseDto create(Long institutionId, AcademicYearRequestDto request);
    AcademicYearResponseDto update(Long id, AcademicYearRequestDto request);
    AcademicYearResponseDto findById(Long id);
    AcademicYearResponseDto findByUniqueId(String uniqueId);
    List<AcademicYearResponseDto> findAllByInstitutionId(Long institutionId);
    AcademicYearResponseDto findCurrentByInstitutionId(Long institutionId);
    AcademicYearResponseDto findActiveByInstitutionId(Long institutionId);
    AcademicYearResponseDto setAsCurrent(Long id);
    AcademicYearResponseDto setAsActive(Long id);
    void delete(Long id);
    List<AcademicYearResponseDto> findPendingPromotions(Long institutionId);
}
