package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

import com.smartcampus.campusIntellect.enums.DocumentType;

@Entity
@Table(name = "STUDENT_DOCUMENT")
@AssociationOverrides({
    @AssociationOverride(name = "creator", joinColumns = @JoinColumn(name = "CREATOR_FK")),
    @AssociationOverride(name = "lastModifier", joinColumns = @JoinColumn(name = "LAST_MODIFIER_FK"))
})
@Data
@EqualsAndHashCode(callSuper = false)
public class StudentDocument extends Base {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    @NotNull(message = "Student is required")
    private Student student;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "DOCUMENT_TYPE", nullable = false)
    @NotNull(message = "Document type is required")
    private DocumentType documentType; // AADHAR, TENTH_MARKSHEET, TWELFTH_MARKSHEET, GRADUATION_CERTIFICATE, PHOTO, SIGNATURE, CASTE_CERTIFICATE, INCOME_CERTIFICATE, MEDICAL_CERTIFICATE, TRANSFER_CERTIFICATE, OTHER
    
    @NotBlank(message = "Document name is required")
    @Column(name = "DOCUMENT_NAME", nullable = false)
    private String documentName;
    
    @Column(name = "FILE_PATH", nullable = false, length = 500)
    @NotBlank(message = "File path is required")
    private String filePath;
    
    @Column(name = "FILE_SIZE")
    private Long fileSize; // in bytes
    
    @Column(name = "MIME_TYPE")
    private String mimeType;
    
    @Column(name = "ORIGINAL_FILE_NAME")
    private String originalFileName;
    
    @Column(name = "IS_VERIFIED")
    private Boolean isVerified = false;
    
    @Column(name = "VERIFIED_DATE")
    private LocalDate verifiedDate;
    
    @Column(name = "VERIFIED_BY")
    private String verifiedBy;
    
    @Column(name = "REMARKS", length = 500)
    private String remarks;
    
    @Column(name = "EXPIRY_DATE")
    private LocalDate expiryDate; // For documents like Aadhar with expiry
}
