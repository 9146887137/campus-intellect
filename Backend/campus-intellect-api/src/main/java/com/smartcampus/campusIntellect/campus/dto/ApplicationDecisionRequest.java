package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.ApplicationDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * The institution's answer to an application.
 *
 * <p>Who decided and when are not here: both come from the caller's token and the clock, which
 * is what makes the decision attributable rather than claimed.
 */
@Getter
@Setter
public class ApplicationDecisionRequest {

    @NotNull(message = "decision is required")
    private ApplicationDecision decision;

    /** What the institution scored them, where it scores applicants. */
    private BigDecimal meritScore;

    /** Their place in the merit list, where one is kept. */
    private Integer meritRank;

    /**
     * Why.
     *
     * <p>Optional for a selection, where the reason is obvious, and worth insisting on for a
     * rejection - which the service does, because "no" is the decision somebody will be asked
     * to explain months later.
     */
    @Size(max = 1000, message = "remarks must be at most 1000 characters")
    private String remarks;
}
