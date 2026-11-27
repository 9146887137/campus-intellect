package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class DocumentVerificationActivityDto {
    private Long documentId;
    private Long studentId;
    private String studentName;
    private String documentType;
    private String documentName;
    private String verificationStatus; // VERIFIED, REJECTED
    private LocalDate verificationDate;
    private String verifiedBy;
    private String remarks;
}
