package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * The assistant's reading of what somebody is strong at.
 *
 * <p>Written from this institution's own records - their qualification, their specialisation,
 * what they teach, how those courses did and what students said - and from nothing else. It is
 * an opinion about figures the reader can see on the same screen, which is what makes it
 * checkable rather than a verdict handed down.
 *
 * <p>Carries the prompt it came from, so a reader can tell which wording produced it, and the
 * fact that it is generated is said on the screen rather than implied.
 */
@Getter
@Setter
public class StaffExpertiseResponse {

    private String staffPublicId;

    /**
     * Where the assistant places them: EMERGING, ESTABLISHED, ADVANCED or DISTINGUISHED.
     *
     * <p>A word rather than a score. A number would invite comparisons the evidence does not
     * support, and nothing here is precise enough to rank people by.
     */
    private String level;

    /** One sentence saying what they are strongest at. */
    private String headline;

    /** A few short phrases, each naming a strength. */
    private List<String> strengths;

    /** A few short phrases, each naming something to develop. */
    private List<String> development;

    /** The figures the reading was made from, so it can be checked. */
    private List<String> evidence;

    /** Which prompt produced it. */
    private String promptName;
}
