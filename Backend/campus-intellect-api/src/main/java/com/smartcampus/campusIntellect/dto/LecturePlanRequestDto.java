package com.smartcampus.campusIntellect.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LecturePlanRequestDto {

    @NotBlank
    private String title;

    private String description;
    private String syllabusUnit;

    @NotNull
    private LocalDate lectureDate;

    @NotNull
    private LocalTime startTime;

    private LocalTime endTime;

    @NotBlank
    private String location;

    @NotNull
    private Long institutionId;

    @NotNull
    private Long classInfoId;

    @NotNull
    private Long subjectId;

    @NotNull
    private Long assignedTeacherId;

    private boolean publishNow = true;

    private List<LectureSubtaskDto> subtasks = new ArrayList<>();
}
