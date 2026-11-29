package com.smartcampus.campusIntellect.campus.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link StudentCodeGenerator}.
 *
 * <p>A code is read off an identity card and typed into a search box, so what matters is that
 * it is recognisable and that it cannot grow past the column that holds it.
 */
class StudentCodeGeneratorTest {

    private final StudentCodeGenerator generator = new StudentCodeGenerator(3, 4, 3);

    @Test
    @DisplayName("builds a student code from the institution, the kind and the number")
    void buildsAStudentCode() {
        assertThat(generator.candidate("DIT-PUNE", 7)).isEqualTo("DIT-STU-0007");
    }

    @Test
    @DisplayName("takes the letters from the first segment of the institution's code")
    void takesTheFirstSegment() {
        // DIT-PUNE and DIT-NASHIK would otherwise give every student the same middle part.
        assertThat(generator.candidate("DIT-NASHIK", 1)).startsWith("DIT-STU-");
    }

    @Test
    @DisplayName("falls back to STU when the institution's code has no letters")
    void fallsBackWithoutLetters() {
        assertThat(generator.candidate("---", 1)).isEqualTo("STU-STU-0001");
        assertThat(generator.candidate(null, 1)).isEqualTo("STU-STU-0001");
    }

    @Test
    @DisplayName("numbers from one, however a caller counts")
    void numbersFromOne() {
        assertThat(generator.candidate("DIT", 0)).isEqualTo("DIT-STU-0001");
        assertThat(generator.candidate("DIT", -4)).isEqualTo("DIT-STU-0001");
    }

    @Test
    @DisplayName("builds a roll number from the batch, so a class list says which class")
    void buildsARollNumber() {
        assertThat(generator.rollCandidate("DM26", 7)).isEqualTo("DM26-007");
    }

    @Test
    @DisplayName("gives a bare number where the batch has no code")
    void rollWithoutABatchCode() {
        assertThat(generator.rollCandidate(null, 7)).isEqualTo("007");
        assertThat(generator.rollCandidate("  ", 7)).isEqualTo("007");
    }
}
