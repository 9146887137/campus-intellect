package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * What the department's own numbers say about it.
 *
 * <p>The findings are derived from the records, not written by a language model. Each one states
 * the rule it came from and the figures behind it, so a reader can check it rather than take it
 * on trust - which is the difference between an insight and a guess.
 */
@Getter
@Setter
public class DepartmentInsightResponse {

    /** When the findings were worked out, so a stale page is obvious. */
    private String generatedAt;

    /** The findings, most serious first. */
    private List<Insight> insights;

    /** One finding. */
    @Getter
    @Setter
    public static class Insight {

        /** Stable identifier for the rule, such as {@code staff.none}. */
        private String key;

        /** A multilingual label key for the heading, resolved by the interface. */
        private String titleKey;

        /** The finding in a sentence, already filled in with the figures. */
        private String message;

        /** How much it matters: {@code CRITICAL}, {@code WARNING} or {@code INFO}. */
        private String severity;

        /** The figure the finding rests on, where there is one. */
        private String evidence;
    }
}
