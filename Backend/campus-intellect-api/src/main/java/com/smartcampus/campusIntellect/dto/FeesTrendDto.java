package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class FeesTrendDto {
    private LocalDate date;
    private String period; // "Week 1", "January", etc.
    private BigDecimal collectedAmount;
    private BigDecimal pendingAmount;
    private Long transactionCount;
}
