package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class DepartmentFeesStatsDto {
    private Long departmentId;
    private String departmentName;
    private BigDecimal totalFees;
    private BigDecimal collectedFees;
    private BigDecimal pendingFees;
    private Long studentCount;
    private Double collectionPercentage;
}
