package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * The letter an applicant receives, as the server rendered it.
 *
 * <p>Rendered here rather than in the browser so that what is printed, what is emailed and
 * what is stamped are the same document. A screen that built its own copy would be a second
 * version of a legal-ish text, and the two would say different things the first time one was
 * edited.
 */
@Getter
@Setter
public class AdmissionLetterResponse {

    /** ACKNOWLEDGEMENT, OFFER or CONFIRMATION - decided by the stage, not by the caller. */
    private String kind;

    private String title;

    /** What somebody quotes on the phone: the offer number, else the application number. */
    private String reference;

    private LocalDate issuedOn;

    /** The letter itself. */
    private String html;

    /** How it is printed, so the browser and the printer agree. */
    private String css;

    /**
     * Whether the institution has stamped it.
     *
     * <p>True once there is something to stand behind - an accepted offer, or a student on the
     * rolls. Before that the letter is a statement of where the application has reached, and
     * stamping it would be the institution signing something it has not decided.
     */
    private boolean stamped;

    /**
     * The code printed on the stamp, where there is one.
     *
     * <p>Computed from the letter's own facts with a key only the server holds, so a letter
     * whose figures were altered no longer matches the code it carries.
     */
    private String stampCode;
}
