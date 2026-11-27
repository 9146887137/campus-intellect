package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

import com.smartcampus.campusIntellect.enums.DocumentStatus;

@Entity
@Table(name = "DOCUMENT")
@Data
@EqualsAndHashCode(callSuper = false)
public class Document extends Base{
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Unique ID is required")
    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    @NotNull(message = "Student is required")
    private Student student;
    
    @NotBlank(message = "Document type is required")
    @Column(name = "DOCUMENT_TYPE")
    private String documentType; // TC, BONAFIDE, MARKSHEET, CERTIFICATE
    
    @NotBlank(message = "Document number is required")
    @Column(name = "DOCUMENT_NUMBER")
    private String documentNumber;
    
    @Column(name = "FILE_PATH")
    private String filePath;
    
    @Column(name = "FILE_NAME")
    private String fileName;
    
    @Enumerated(EnumType.STRING)
    @NotNull(message = "Document status is required")
    @Column(name = "STATUS")
    private DocumentStatus status;

    @Column(name = "REMARKS")
    private String remarks;
    
    @Column(name = "GENERATED_AT")
    private LocalDateTime generatedAt;
    
    // Approval workflow fields
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "HOD_FK")
    private Teacher hod; // HOD who approves/rejects
    
    @Column(name = "HOD_APPROVAL_REASON")
    private String hodApprovalReason; // Reason for approval/rejection
    
    @Column(name = "HOD_APPROVED_AT")
    private LocalDateTime hodApprovedAt; // When HOD approved/rejected
    
    @Column(name = "ISSUED_AT")
    private LocalDateTime issuedAt; // When document was issued to student
}
