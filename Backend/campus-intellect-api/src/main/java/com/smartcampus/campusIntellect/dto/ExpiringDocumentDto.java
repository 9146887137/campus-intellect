package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ExpiringDocumentDto {
    private Long documentId;
    private Long studentId;
    private String studentCode;
    private String studentName;
    private String documentType;
    private String documentName;
    private LocalDate expiryDate;
    private Long daysUntilExpiry;
    private String departmentName;
}
