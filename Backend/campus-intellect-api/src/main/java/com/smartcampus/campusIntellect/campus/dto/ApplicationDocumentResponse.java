package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.DocumentVerification;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * One line of the documents checklist.
 *
 * <p>Every line the institution asks for appears, whether or not anything has been produced
 * against it - a checklist that only listed what arrived would be a list of what is done
 * rather than a list of what is needed.
 */
@Getter
@Setter
public class ApplicationDocumentResponse {

    /** The identifier the API exposes, or null where nothing has been uploaded yet. */
    private String publicId;

    /** MARK_SHEET_12, ID_PROOF, PHOTO - from the institution's own list. */
    private String documentType;

    /** That type in words, for a screen that should not be translating codes. */
    private String label;

    /** Whether the institution asks every applicant for this one. */
    private boolean required;

    /** Whether anything has been produced against it. */
    private boolean uploaded;

    private String fileName;
    private String contentType;
    private Long sizeBytes;
    private String documentNumber;

    /** Null until something is uploaded. */
    private DocumentVerification verificationStatus;

    private String verifiedByName;
    private LocalDateTime verifiedAt;
    private String rejectionReason;
    private LocalDateTime uploadedAt;
}
