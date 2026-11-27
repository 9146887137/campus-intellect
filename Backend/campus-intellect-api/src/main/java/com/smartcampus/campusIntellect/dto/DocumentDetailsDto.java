package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;

import com.smartcampus.campusIntellect.enums.DocumentType;
import org.springframework.web.multipart.MultipartFile;

@Data
public class DocumentDetailsDto {
    
    private Long id; // For updates
    
    @NotNull(message = "Document type is required")
    private DocumentType documentType;
    
    @NotBlank(message = "Document name is required")
    private String documentName;
    
    private String filePath; // Set after file upload
    
    private Long fileSize;
    
    private String mimeType;
    
    private String originalFileName;
    
    private String remarks;
    
    private LocalDate expiryDate;
    
    // For file upload (not persisted)
    private transient MultipartFile file;
}
