package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.OfferStatus;
import com.smartcampus.campusIntellect.campus.model.OfferType;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A place offered, as a screen shows it. */
@Getter
@Setter
public class AdmissionOfferResponse {

    private String publicId;
    private String offerNumber;

    private String programPublicId;
    private String programName;
    private String batchPublicId;
    private String batchName;

    private OfferType offerType;
    private LocalDateTime issuedAt;
    private LocalDateTime expiresAt;
    private BigDecimal tokenAmount;
    private OfferStatus status;
    private LocalDateTime respondedAt;
    private String declineReason;

    /** Whether it can still be answered: issued, and not past its date. */
    private boolean live;

    /** Who issued it, resolved from campus-core. */
    private String issuedByName;
}
