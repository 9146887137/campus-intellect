package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class DocumentResponseDto {
    
    private Long id;
    private String uniqueId;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private String documentType;
    private String documentNumber;
    private String status;
    private String remarks;
    private String filePath;
    private String fileName;
    private LocalDateTime generatedAt;
    private LocalDateTime issuedAt;
    
    // Approval workflow fields
    private Long hodId;
    private String hodName;
    private String hodApprovalReason;
    private LocalDateTime hodApprovedAt;
    
    // Timestamps
    private LocalDateTime createdTime;
    private LocalDateTime modifiedTime;
}
