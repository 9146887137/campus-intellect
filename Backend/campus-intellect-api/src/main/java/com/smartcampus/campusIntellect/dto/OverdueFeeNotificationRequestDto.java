package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class OverdueFeeNotificationRequestDto {
    @NotNull(message = "Student ID is required")
    private Long studentId;

    @NotNull(message = "Institution ID is required")
    private Long institutionId;

    private String feeType;
    private String feeName;
    private BigDecimal dueAmount;
    private LocalDate dueDate;
    private Long daysOverdue;
}
