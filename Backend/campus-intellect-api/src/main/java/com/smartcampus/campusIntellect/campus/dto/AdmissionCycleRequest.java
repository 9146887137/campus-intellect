package com.smartcampus.campusIntellect.campus.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * What opening an intake needs.
 *
 * <p>Neither the institute nor the institution appears: the server takes both from the token.
 * The academic year is not here either - an intake is for the year the institution is admitting
 * to, which the calendar already knows.
 */
@Getter
@Setter
public class AdmissionCycleRequest {

    @NotBlank(message = "code is required")
    @Size(max = 30, message = "code must be at most 30 characters")
    private String code;

    @NotBlank(message = "name is required")
    @Size(max = 150, message = "name must be at most 150 characters")
    private String name;

    @NotNull(message = "opensOn is required")
    private LocalDate opensOn;

    @NotNull(message = "closesOn is required")
    private LocalDate closesOn;

    @DecimalMin(value = "0.0", message = "applicationFee cannot be negative")
    private BigDecimal applicationFee;

    /**
     * How many days an offer from this intake stands.
     *
     * <p>Bounded at both ends: an offer that expires the same day cannot be answered, and one
     * that stands for a year is not a deadline.
     */
    @Min(value = 1, message = "offerValidityDays must be at least 1")
    @Max(value = 180, message = "offerValidityDays must be at most 180")
    private Integer offerValidityDays;

    /** Whether applicants may apply themselves, rather than at a desk. */
    private Boolean online;
}
