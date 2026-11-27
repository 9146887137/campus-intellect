package com.smartcampus.campusIntellect.service;

import java.time.LocalDate;
import java.util.List;
import com.smartcampus.campusIntellect.dto.LecturePlanRequestDto;
import com.smartcampus.campusIntellect.dto.LecturePlanResponseDto;
import com.smartcampus.campusIntellect.dto.LectureSubtaskDto;
import com.smartcampus.campusIntellect.dto.LectureSubtaskGenerateRequestDto;
import com.smartcampus.campusIntellect.dto.LectureTeacherResponseDto;

public interface LecturePlanService {

    LecturePlanResponseDto create(LecturePlanRequestDto request);

    LecturePlanResponseDto getById(Long id);

    List<LecturePlanResponseDto> getCalendarForInstitution(Long institutionId, LocalDate start, LocalDate end, Long classInfoId);

    List<LecturePlanResponseDto> getMyAssignments(Long userId, LocalDate start, LocalDate end, Long classInfoId);

    LecturePlanResponseDto applyTeacherResponse(Long lecturePlanId, Long userId, LectureTeacherResponseDto dto);

    List<LectureSubtaskDto> generateSubtasks(LectureSubtaskGenerateRequestDto request);
}
