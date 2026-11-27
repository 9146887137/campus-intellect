package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class VerificationTrendDto {
    private LocalDate date;
    private String period;
    private Long verifiedCount;
    private Long pendingCount;
    private Long rejectedCount;
}
