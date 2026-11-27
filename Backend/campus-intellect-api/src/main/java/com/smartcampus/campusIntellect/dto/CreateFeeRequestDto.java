package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.enums.FeeType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreateFeeRequestDto {

    @NotNull(message = "Institution ID is required")
    private Long institutionId;

    @NotNull(message = "Department ID is required")
    private Long departmentId;

    /** Optional. If null, fee is created for all students in the department. If set, only students in this class. */
    private Long classId;

    @NotNull(message = "Fee type is required")
    private FeeType feeType;

    @NotNull(message = "Fee name is required")
    private String feeName;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    private BigDecimal amount;

    private LocalDate dueDate;

    private Integer academicYear;

    private String semester;

    /** Send in-app notification and email reminder to each affected student. Default true. */
    private Boolean sendReminder = true;
}
