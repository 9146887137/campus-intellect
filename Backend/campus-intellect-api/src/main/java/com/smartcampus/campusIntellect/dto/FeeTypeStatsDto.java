package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class FeeTypeStatsDto {
    private String feeType; // ADMISSION, TUITION, EXAM, etc.
    private Long count;
    private BigDecimal totalAmount;
    private BigDecimal collectedAmount;
    private BigDecimal pendingAmount;
    private Double collectionPercentage;
}
