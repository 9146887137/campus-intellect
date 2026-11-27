package com.smartcampus.campusIntellect.service;

import java.util.List;
import java.util.Map;

import com.smartcampus.campusIntellect.dto.StudentRequestDto;
import com.smartcampus.campusIntellect.dto.StudentResponseDto;

public interface StudentService {
    StudentResponseDto findCurrentStudent();
    StudentResponseDto create(StudentRequestDto request);
    StudentResponseDto update(Long id, StudentRequestDto request);
    StudentResponseDto findById(Long id);
    StudentResponseDto findByUniqueId(String uniqueId);
    List<StudentResponseDto> findAll();
    List<StudentResponseDto> findAllByInstitutionId(Long institutionId);
    List<StudentResponseDto> findAllByClassId(Long classId);
    List<StudentResponseDto> findAllByInstitutionIdAndDepartmentId(Long institutionId, Long departmentId);
    List<StudentResponseDto> search(Map<String, Object> filter, String orderBy, int offset, int limit);
    void deleteById(Long id);
}
