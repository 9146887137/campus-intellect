package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class DocumentTypeStatsDto {
    private String documentType;
    private Long totalCount;
    private Long verifiedCount;
    private Long pendingCount;
    private Long rejectedCount;
    private Double verificationPercentage;
}
