package com.smartcampus.campusIntellect.service;

import java.util.List;
import com.smartcampus.campusIntellect.dto.SubjectRequestDto;
import com.smartcampus.campusIntellect.dto.SubjectResponseDto;

public interface SubjectService {
    SubjectResponseDto create(SubjectRequestDto request);
    SubjectResponseDto update(Long subjectId, SubjectRequestDto request);
    SubjectResponseDto findById(Long subjectId);
    List<SubjectResponseDto> findAllByClassId(Long classId);
    void delete(Long subjectId);
}
