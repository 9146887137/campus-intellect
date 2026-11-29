package com.smartcampus.campusIntellect.campus.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/**
 * Builds the code a department is proposed, from the institution and the department's name.
 *
 * <p>Shape: {@code DIT-CSE-01} - who runs it, what it is, and which one. A code is read aloud in
 * corridors, printed on receipts and typed into search boxes, so it is built from parts a person
 * recognises rather than from a sequence nobody can place.
 *
 * <p>A component of its own, with no database in it: given the same name and institution it
 * always produces the same candidates, which makes it testable without a schema. Whether a
 * candidate is free is the service's question, not this one's.
 */
@Component("campusDepartmentCodeGenerator")
public class DepartmentCodeGenerator {

    /** Words that carry no meaning in an abbreviation. */
    private static final Set<String> NOISE = Set.of("of", "and", "the", "for", "in", "on", "at", "&");

    private static final String SEPARATOR = "-";
    private static final int MAX_LENGTH = 20;

    private final int instituteLetters;
    private final int nameLetters;

    /**
     * @param instituteLetters how many letters of the institution to keep
     * @param nameLetters      how many letters of the department name to keep
     */
    public DepartmentCodeGenerator(
            @Value("${campus.department-code.institute-letters:3}") int instituteLetters,
            @Value("${campus.department-code.name-letters:4}") int nameLetters) {
        // Constructor injection, not fields: a generator built with `new` in a test would
        // otherwise have zeros here and quietly produce "--01" instead of failing to compile.
        this.instituteLetters = instituteLetters;
        this.nameLetters = nameLetters;
    }

    /**
     * The code to try for a given attempt.
     *
     * @param institutionCode the institution's own code, such as {@code DIT-PUNE}
     * @param departmentName  what the department is called
     * @param attempt         1 for the first candidate, 2 for the next, and so on
     * @return the candidate, such as {@code DIT-CSE-01}
     */
    public String candidate(String institutionCode, String departmentName, int attempt) {
        String institute = lettersOf(institutionCode, instituteLetters);
        String department = abbreviate(departmentName);
        String sequence = String.format("%02d", attempt);

        return trim(institute + SEPARATOR + department + SEPARATOR + sequence);
    }

    /**
     * The letters an institution contributes.
     *
     * <p>Taken from the first segment of its code, so {@code DIT-PUNE} gives {@code DIT} rather
     * than {@code DITP}: the part before the dash is the institution, what follows is usually a
     * campus or a city.
     */
    private String lettersOf(String institutionCode, int count) {
        String source = institutionCode == null ? "" : institutionCode.split("[-_ ]")[0];
        String letters = source.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);

        if (letters.isEmpty()) {
            return "DEP";
        }
        return letters.length() <= count ? letters : letters.substring(0, count);
    }

    /**
     * The department's name as an abbreviation.
     *
     * <p>Initials where there are several meaningful words - "Computer Science and Engineering"
     * gives CSE, because that is what everybody already calls it - and the opening letters where
     * there is only one, so "Mathematics" gives MATH rather than a bare M.
     */
    private String abbreviate(String departmentName) {
        String[] words = (departmentName == null ? "" : departmentName)
                .trim()
                .split("\\s+");

        StringBuilder initials = new StringBuilder();
        for (String word : words) {
            String clean = word.replaceAll("[^A-Za-z0-9]", "");
            if (clean.isEmpty() || NOISE.contains(clean.toLowerCase(Locale.ROOT))) {
                continue;
            }
            initials.append(Character.toUpperCase(clean.charAt(0)));
        }

        if (initials.length() >= 2) {
            return cap(initials.toString());
        }

        String single = (departmentName == null ? "" : departmentName)
                .replaceAll("[^A-Za-z0-9]", "")
                .toUpperCase(Locale.ROOT);

        return single.isEmpty() ? "GEN" : cap(single);
    }

    private String cap(String value) {
        return value.length() <= nameLetters ? value : value.substring(0, nameLetters);
    }

    /** The column holds twenty characters; a candidate that would not fit is cut from the middle. */
    private String trim(String code) {
        return code.length() <= MAX_LENGTH ? code : code.substring(0, MAX_LENGTH);
    }
}
