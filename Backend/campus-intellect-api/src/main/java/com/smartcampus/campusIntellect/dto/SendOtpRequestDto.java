package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SendOtpRequestDto {

    @NotNull(message = "Student ID is required")
    private Long studentId;
}
