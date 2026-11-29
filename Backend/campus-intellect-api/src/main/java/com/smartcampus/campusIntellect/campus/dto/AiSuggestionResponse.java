package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * Text an assistant proposed, for a person to accept, edit or ignore.
 *
 * <p>A suggestion, never a saved value: nothing written here reaches the database until somebody
 * presses save on the form it was dropped into. That is the whole contract, and why the field is
 * called what it is.
 */
@Getter
@Setter
public class AiSuggestionResponse {

    /** The proposed text. */
    private String suggestion;

    /** When it was generated, so a stale panel is obvious. */
    private String generatedAt;

    /**
     * Which stored prompt produced it.
     *
     * <p>Returned so a bad suggestion can be traced to the prompt that asked for it, and fixed
     * there rather than argued about.
     */
    private String promptName;
}
