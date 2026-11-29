package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * How an intake is going: how many applications are at each stage.
 *
 * <p>Counted from the applications themselves rather than kept as totals. A stored figure would
 * be right until the first correction and wrong quietly thereafter.
 */
@Getter
@Setter
public class AdmissionFunnelResponse {

    private String cyclePublicId;
    private String cycleName;

    /** Every application filed under the intake. */
    private long total;

    /** Those that reached a student record. */
    private long enrolled;

    /** Those that ended without one. */
    private long closed;

    private List<StageCount> stages;

    /** One stage, and how many are at it. */
    @Getter
    @Setter
    public static class StageCount {
        private String stage;
        private long applications;
    }
}
