package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * One document an applicant produced against their application.
 *
 * <p>The row is the institution's record that it was produced and what was made of it; the
 * bytes live in {@link FileObject}. Keeping them apart is what lets a file be replaced on a
 * resubmit without losing the fact that the first one was rejected, and what keeps the
 * storage details out of every screen that only wants to know whether the mark sheet is in.
 */
@Entity(name = "CampusApplicationDocument")
@Table(name = "APPLICATION_DOCUMENT")
@Getter
@Setter
public class ApplicationDocument extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "CUSTOMER_ID")
    private Long customerId;

    @Column(name = "APPLICATION_ID")
    private Long applicationId;

    /** What it is meant to be: MARK_SHEET_12, ID_PROOF, PHOTO. The institution's own list. */
    @Column(name = "DOCUMENT_TYPE", length = 40)
    private String documentType;

    @Column(name = "FILE_ID")
    private Long fileId;

    /** The number on the certificate, where it has one worth recording. */
    @Column(name = "DOCUMENT_NUMBER", length = 60)
    private String documentNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "VERIFICATION_STATUS", length = 20)
    private DocumentVerification verificationStatus;

    @Column(name = "VERIFIED_BY")
    private Long verifiedBy;

    @Column(name = "VERIFIED_AT")
    private LocalDateTime verifiedAt;

    @Column(name = "REJECTION_REASON", length = 500)
    private String rejectionReason;
}
