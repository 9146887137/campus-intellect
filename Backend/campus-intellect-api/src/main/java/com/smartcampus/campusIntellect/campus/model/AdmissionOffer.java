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
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A place, offered.
 *
 * <p>Issued against a selected application and for a named programme and batch, because a place
 * nobody can name is not a place. The database keeps one live offer per application through a
 * generated guard column, so an applicant cannot hold two at once; this entity does not map
 * that column, since a service able to write it could put a second live offer in.
 */
@Entity(name = "CampusAdmissionOffer")
@Table(name = "ADMISSION_OFFER")
@Getter
@Setter
public class AdmissionOffer extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "APPLICATION_ID", nullable = false)
    private Long applicationId;

    @Column(name = "PROGRAM_ID", nullable = false)
    private Long programId;

    /** The intake group they would join. */
    @Column(name = "BATCH_ID", nullable = false)
    private Long batchId;

    @Column(name = "OFFER_NUMBER", nullable = false, length = 30)
    private String offerNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "OFFER_TYPE", nullable = false, length = 20)
    private OfferType offerType = OfferType.PROVISIONAL;

    @Column(name = "ISSUED_AT", nullable = false)
    private LocalDateTime issuedAt;

    /** After this, the offer is dead whatever anybody does. */
    @Column(name = "EXPIRES_AT", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "TOKEN_AMOUNT")
    private BigDecimal tokenAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private OfferStatus status = OfferStatus.ISSUED;

    @Column(name = "RESPONDED_AT")
    private LocalDateTime respondedAt;

    @Column(name = "DECLINE_REASON", length = 500)
    private String declineReason;

    /** The campus-core user who issued it, from their token. */
    @Column(name = "ISSUED_BY")
    private Long issuedBy;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
