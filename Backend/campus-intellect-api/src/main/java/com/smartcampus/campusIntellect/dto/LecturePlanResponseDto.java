package com.smartcampus.campusIntellect.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Data;

@Data
public class LecturePlanResponseDto {
    private Long id;
    private String title;
    private String description;
    private String syllabusUnit;
    private LocalDate lectureDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String location;
    private Long institutionId;
    private Long classInfoId;
    private String classDisplayName;
    private Long subjectId;
    private String subjectName;
    private Long assignedTeacherId;
    private String assignedTeacherName;
    private String publishStatus;
    private String teacherResponse;
    private String teacherQuery;
    private LocalDateTime respondedAt;
    private List<LectureSubtaskDto> subtasks = new ArrayList<>();
}
