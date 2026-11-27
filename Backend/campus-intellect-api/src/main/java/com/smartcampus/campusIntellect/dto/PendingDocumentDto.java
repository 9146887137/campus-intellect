package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class PendingDocumentDto {
    private Long documentId;
    private Long studentId;
    private String studentCode;
    private String studentName;
    private String documentType;
    private String documentName;
    private LocalDate uploadedDate;
    private Long daysPending;
    private String departmentName;
    private String className;
}
