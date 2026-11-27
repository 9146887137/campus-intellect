package com.smartcampus.campusIntellect.service;

import java.util.List;

import com.smartcampus.campusIntellect.dto.ClassInfoRequestDto;
import com.smartcampus.campusIntellect.dto.ClassInfoResponseDto;
import com.smartcampus.campusIntellect.model.ClassInfo;

public interface ClassInfoService {
    List<ClassInfoResponseDto> findAllByInstitutionId(Long institutionId);
    List<ClassInfoResponseDto> findAllByDepartmentId(Long departmentId);
    ClassInfoResponseDto create(ClassInfoRequestDto request);
    ClassInfoResponseDto update(Long classId, ClassInfoRequestDto request);
    ClassInfoResponseDto findById(Long classId);
    void delete(Long classId);
    void unassignDepartmentFromAllClasses(Long departmentId, List<ClassInfo> classes);
}
