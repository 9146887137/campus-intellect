package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DocumentApprovalRequestDto {
    
    @NotNull(message = "Document ID is required")
    private Long documentId;
    
    @NotBlank(message = "Reason is required")
    private String reason;
    
    private Long hodId; // HOD who is approving/rejecting
}
