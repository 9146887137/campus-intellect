package com.smartcampus.campusIntellect.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class MeetingEventResponseDto {

    private Long id;
    private String title;
    private String description;
    private LocalDate eventDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String location;
    private Integer expectedAttendees;
    private String status;
    private Long institutionId;
    private List<TeacherGroupSimpleDto> invitedTeacherGroups = new ArrayList<>();
}
