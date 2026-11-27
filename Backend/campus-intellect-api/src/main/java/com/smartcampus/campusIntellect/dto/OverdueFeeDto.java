package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class OverdueFeeDto {
    private Long feeId;
    private Long studentId;
    private String studentCode;
    private String studentName;
    private String feeType;
    private String feeName;
    private BigDecimal dueAmount;
    private LocalDate dueDate;
    private Long daysOverdue;
    private String departmentName;
    private String className;
}
