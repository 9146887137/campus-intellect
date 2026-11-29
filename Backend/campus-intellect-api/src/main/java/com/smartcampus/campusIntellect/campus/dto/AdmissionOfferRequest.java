package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.OfferType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * What issuing an offer needs.
 *
 * <p>The programme comes from the application; only the batch has to be named, because an
 * institution with two intakes a year needs to say which one the place is in.
 *
 * <p>The expiry is not here. It is the intake's offer validity counted from today, so two
 * applicants to the same cycle are given the same number of days whoever issued their offer.
 */
@Getter
@Setter
public class AdmissionOfferRequest {

    /** The intake group the place is in. */
    @NotBlank(message = "batchPublicId is required")
    @Size(max = 26, message = "batchPublicId must be at most 26 characters")
    private String batchPublicId;

    /** Provisional when it is left out: most offers are conditional on something. */
    private OfferType offerType;

    /** What they must pay to hold the place, where the institution asks for one. */
    @DecimalMin(value = "0.0", message = "tokenAmount cannot be negative")
    private BigDecimal tokenAmount;
}
