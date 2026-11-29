package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * A code proposed for a record that does not exist yet.
 *
 * <p>Free when it was proposed, and not reserved: two people filling in the same form at the
 * same moment can be handed the same code, and the second save is refused with the usual
 * duplicate message. Holding a code for somebody who may never press save would leak gaps into
 * the numbering.
 */
@Getter
@Setter
public class CodeSuggestionResponse {

    /** The proposed code, such as {@code DIT-CSE-01}. */
    private String code;

    /** How many candidates were already taken before this one was free. */
    private int attemptsTried;
}
