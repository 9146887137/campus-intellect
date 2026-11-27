package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateAttendanceSessionRequestDto {

    @NotBlank(message = "Session name is required")
    private String name;

    private String description;

    private String locationCode;

    @NotNull(message = "Institution ID is required")
    private Long institutionId;

    private Long classId;
}
