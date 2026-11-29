package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Builds the employee code a new member of staff is proposed.
 *
 * <p>Shape: {@code DIT-FAC-0007} - who employs them, what kind of post it is, and which one.
 * Read off an identity card and typed into a search box, so it is built from parts a person
 * recognises rather than from a bare sequence.
 *
 * <p>The counter is not kept here. This component turns a number into a code; which numbers are
 * already taken is the service's question, and keeping that out means the same name and
 * institution always produce the same candidates, which makes this testable without a schema.
 */
@Component("campusStaffCodeGenerator")
public class StaffCodeGenerator {

    private static final String SEPARATOR = "-";
    private static final int MAX_LENGTH = 30;

    private final int instituteLetters;
    private final int sequenceDigits;

    /**
     * @param instituteLetters how many letters of the institution to keep
     * @param sequenceDigits   how many digits the running number is padded to
     */
    public StaffCodeGenerator(
            @Value("${campus.staff-code.institute-letters:3}") int instituteLetters,
            @Value("${campus.staff-code.sequence-digits:4}") int sequenceDigits) {
        // Constructor injection, not fields: a generator built with `new` in a test would
        // otherwise have zeros here and quietly produce "--0" instead of failing to compile.
        this.instituteLetters = instituteLetters;
        this.sequenceDigits = sequenceDigits;
    }

    /**
     * The code to try for a given number.
     *
     * @param institutionCode the institution's own code, such as {@code DIT-PUNE}
     * @param category        the kind of post, which decides the middle part
     * @param sequence        1 for the first candidate, 2 for the next, and so on
     * @return the candidate, such as {@code DIT-FAC-0001}
     */
    public String candidate(String institutionCode, StaffCategory category, int sequence) {
        String institute = lettersOf(institutionCode);
        String kind = kindOf(category);
        String number = String.format("%0" + sequenceDigits + "d", sequence);

        return trim(institute + SEPARATOR + kind + SEPARATOR + number);
    }

    /**
     * The letters an institution contributes.
     *
     * <p>Taken from the first segment of its code, so {@code DIT-PUNE} gives {@code DIT}: what
     * follows the dash is usually a campus or a city, which every member of staff would share.
     */
    private String lettersOf(String institutionCode) {
        /* A code of nothing but separators splits into no parts at all, so the first part is
           read defensively: "---" should give the fallback, not an index error in the middle
           of somebody being admitted. */
        String[] parts = institutionCode == null ? new String[0] : institutionCode.split("[-_ ]");
        String source = parts.length == 0 ? "" : parts[0];
        String letters = source.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);

        if (letters.isEmpty()) {
            return "STF";
        }
        return letters.length() <= instituteLetters ? letters : letters.substring(0, instituteLetters);
    }

    /**
     * Three letters for the kind of post.
     *
     * <p>Teaching staff are FAC rather than TEA, because that is the word institutions use for
     * them and a code is meant to be recognised, not decoded.
     */
    private String kindOf(StaffCategory category) {
        if (category == null) {
            return "STF";
        }
        return switch (category) {
            case TEACHING -> "FAC";
            case NON_TEACHING -> "NTS";
            case ADMINISTRATIVE -> "ADM";
            case SUPPORT -> "SUP";
        };
    }

    /** The column holds thirty characters; a candidate that would not fit is cut to length. */
    private String trim(String code) {
        return code.length() <= MAX_LENGTH ? code : code.substring(0, MAX_LENGTH);
    }
}
