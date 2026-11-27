package com.smartcampus.campusIntellect.service;

import java.util.List;
import com.smartcampus.campusIntellect.dto.StudentAcademicRequestDto;
import com.smartcampus.campusIntellect.dto.StudentAcademicResponseDto;
import com.smartcampus.campusIntellect.enums.PromotionStatus;

public interface StudentAcademicService {
    StudentAcademicResponseDto create(StudentAcademicRequestDto request);
    StudentAcademicResponseDto update(Long id, StudentAcademicRequestDto request);
    StudentAcademicResponseDto updatePerformance(Long id, StudentAcademicRequestDto request);
    StudentAcademicResponseDto findById(Long id);
    List<StudentAcademicResponseDto> findAllByStudentId(Long studentId);
    StudentAcademicResponseDto findCurrentByStudentId(Long studentId);
    StudentAcademicResponseDto findByStudentIdAndAcademicYearId(Long studentId, Long academicYearId);
    List<StudentAcademicResponseDto> findAllByAcademicYearId(Long academicYearId);
    List<StudentAcademicResponseDto> findAllByDepartmentIdAndAcademicYearId(Long departmentId, Long academicYearId);
    List<StudentAcademicResponseDto> findByPromotionStatus(Long academicYearId, PromotionStatus status);
    List<StudentAcademicResponseDto> findEligibleForPromotion(Long academicYearId);
    List<StudentAcademicResponseDto> findDetainedStudents(Long academicYearId);
    List<StudentAcademicResponseDto> findGraduatedStudents(Long academicYearId);
    void delete(Long id);
}
