package com.smartcampus.campusIntellect.campus.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Builds the two numbers a new student record is given.
 *
 * <p>An institution holds three identifiers for a student and they are not the same thing:
 *
 * <ul>
 *   <li><b>The student code</b> - {@code DIT-STU-0007} - this product's own, allotted here.
 *       It is what every screen and every report refers to a student by.</li>
 *   <li><b>The registration number</b> - the institution's own, often from a register that
 *       pre-dates the product and printed on the student's identity card. Brought in with the
 *       record rather than invented, because the student already has one.</li>
 *   <li><b>The roll number</b> - their number within a batch, which is how a class list is
 *       ordered and how attendance is called.</li>
 * </ul>
 *
 * <p>The counters are not kept here. This turns a number into a code; which numbers are taken
 * is the service's question, which keeps this testable without a schema.
 */
@Component("campusStudentCodeGenerator")
public class StudentCodeGenerator {

    private static final String SEPARATOR = "-";
    private static final String KIND = "STU";
    private static final int MAX_CODE_LENGTH = 30;
    private static final int MAX_ROLL_LENGTH = 30;

    private final int instituteLetters;
    private final int sequenceDigits;
    private final int rollDigits;

    /**
     * @param instituteLetters how many letters of the institution to keep
     * @param sequenceDigits   how many digits the student code's running number is padded to
     * @param rollDigits       how many digits a roll number is padded to
     */
    public StudentCodeGenerator(
            @Value("${campus.student-code.institute-letters:3}") int instituteLetters,
            @Value("${campus.student-code.sequence-digits:4}") int sequenceDigits,
            @Value("${campus.student-code.roll-digits:3}") int rollDigits) {
        this.instituteLetters = instituteLetters;
        this.sequenceDigits = sequenceDigits;
        this.rollDigits = rollDigits;
    }

    /**
     * The student code to try for a given number.
     *
     * @param institutionCode the institution's own code, such as {@code DIT-PUNE}
     * @param sequence        1 for the first candidate, 2 for the next, and so on
     * @return the candidate, such as {@code DIT-STU-0001}
     */
    public String candidate(String institutionCode, int sequence) {
        String institute = lettersOf(institutionCode);
        String number = String.format("%0" + sequenceDigits + "d", Math.max(sequence, 1));

        return trim(institute + SEPARATOR + KIND + SEPARATOR + number, MAX_CODE_LENGTH);
    }

    /**
     * The roll number to try within a batch.
     *
     * <p>Built from the batch's own code, so a roll number read off a class list says which
     * class it is from: {@code DM26-007}. Where the batch has no code, the student code stands
     * in as the prefix rather than producing a bare number that means nothing on its own.
     *
     * @param batchCode the batch's code, such as {@code DM26}
     * @param sequence  1 for the first candidate, 2 for the next
     * @return the candidate, such as {@code DM26-007}
     */
    public String rollCandidate(String batchCode, int sequence) {
        String prefix = lettersAndDigitsOf(batchCode);
        String number = String.format("%0" + rollDigits + "d", Math.max(sequence, 1));

        if (prefix.isEmpty()) {
            return trim(number, MAX_ROLL_LENGTH);
        }
        return trim(prefix + SEPARATOR + number, MAX_ROLL_LENGTH);
    }

    /**
     * The letters an institution contributes.
     *
     * <p>From the first segment of its code, so {@code DIT-PUNE} gives {@code DIT}: what
     * follows the dash is usually a campus, which every student would share.
     */
    private String lettersOf(String institutionCode) {
        /* A code of nothing but separators splits into no parts at all, so the first part is
           read defensively: "---" should give the fallback, not an index error in the middle
           of somebody being admitted. */
        String[] parts = institutionCode == null ? new String[0] : institutionCode.split("[-_ ]");
        String source = parts.length == 0 ? "" : parts[0];
        String letters = source.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);

        if (letters.isEmpty()) {
            return "STU";
        }
        return letters.length() <= instituteLetters ? letters : letters.substring(0, instituteLetters);
    }

    private String lettersAndDigitsOf(String value) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        return cleaned.length() <= 10 ? cleaned : cleaned.substring(0, 10);
    }

    /** Kept inside what the column holds, so a long institution code cannot break a save. */
    private String trim(String code, int maximum) {
        return code.length() <= maximum ? code : code.substring(0, maximum);
    }
}
