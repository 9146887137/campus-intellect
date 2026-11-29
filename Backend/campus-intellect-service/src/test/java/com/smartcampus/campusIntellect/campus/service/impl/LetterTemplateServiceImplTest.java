package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link LetterTemplateServiceImpl}.
 *
 * <p>These pin down the one thing the service promises: it replaces variables and does
 * nothing else. An applicant writes their own name, and that name is printed on a letter the
 * institution sends - so the interesting cases here are the ones where somebody has written
 * something that is not a name.
 */
class LetterTemplateServiceImplTest {

    private LetterTemplateServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LetterTemplateServiceImpl();
    }

    @Test
    @DisplayName("every variable in the template is filled in")
    void itFillsTheVariablesIn() {
        Map<String, String> values = baseValues();
        values.put("applicantName", "Rahul Deshmukh");
        values.put("reference", "OFR-2026-00001");

        String letter = service.render("letters/admission-letter", values);

        assertThat(letter).contains("Rahul Deshmukh").contains("OFR-2026-00001");
        /* Nothing of the machinery survives into what a reader sees. */
        assertThat(letter).doesNotContain("${");
    }

    @Test
    @DisplayName("a variable nobody supplied becomes nothing, not its own name")
    void anUnknownVariableIsEmptied() {
        String letter = service.render("letters/admission-letter", Map.of());

        assertThat(letter).doesNotContain("${applicantName}").doesNotContain("${");
    }

    @Test
    @DisplayName("a name that looks like markup is printed, not run")
    void itEscapesWhatAnApplicantTyped() {
        Map<String, String> values = baseValues();
        values.put("applicantName", "<script>alert('x')</script>");

        String letter = service.render("letters/admission-letter", values);

        assertThat(letter).doesNotContain("<script>");
        assertThat(letter).contains("&lt;script&gt;");
    }

    @Test
    @DisplayName("the rows and the seal are markup, because this application wrote them")
    void itLeavesItsOwnMarkupAlone() {
        Map<String, String> values = baseValues();
        values.put("factRows", "<tr><th scope=\"row\">Programme</th><td>B.Tech</td></tr>");

        String letter = service.render("letters/admission-letter", values);

        assertThat(letter).contains("<tr><th scope=\"row\">Programme</th><td>B.Tech</td></tr>");
    }

    @Test
    @DisplayName("an ampersand in a name does not break the page it is printed on")
    void itEscapesAmpersandsOnce() {
        Map<String, String> values = baseValues();
        values.put("institutionName", "Arts & Science College");

        String letter = service.render("letters/admission-letter", values);

        assertThat(letter).contains("Arts &amp; Science College");
        assertThat(letter).doesNotContain("&amp;amp;");
    }

    @Test
    @DisplayName("the stylesheet ships with the templates")
    void itReadsTheStylesheet() {
        assertThat(service.stylesheet("letters/admission-letter.css")).contains(".letter");
    }

    @Test
    @DisplayName("a template that is not there is a failure, not an empty letter")
    void aMissingTemplateIsRefused() {
        assertThatThrownBy(() -> service.render("letters/no-such-letter", Map.of()))
                .isInstanceOf(CampusDataAccessException.class);
    }

    private Map<String, String> baseValues() {
        Map<String, String> values = new HashMap<>();
        values.put("institutionName", "Demo Institute of Technology");
        values.put("institutionCode", "DIT-PUNE");
        values.put("applicantName", "Somebody");
        return values;
    }
}
