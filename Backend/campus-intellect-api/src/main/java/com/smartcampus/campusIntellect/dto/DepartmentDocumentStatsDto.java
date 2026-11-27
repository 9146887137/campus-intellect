package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class DepartmentDocumentStatsDto {
    private Long departmentId;
    private String departmentName;
    private Long totalDocuments;
    private Long verifiedDocuments;
    private Long pendingDocuments;
    private Double verificationPercentage;
}
