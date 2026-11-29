package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link StaffCodeGenerator}.
 *
 * <p>Built with {@code new} and explicit settings rather than through Spring: the point of the
 * class is that the same inputs always give the same code, and that is a question about the
 * code it writes, not about wiring.
 */
class StaffCodeGeneratorTest {

    private final StaffCodeGenerator codes = new StaffCodeGenerator(3, 4);

    @Test
    @DisplayName("a teacher's code reads institution, kind of post and number")
    void buildsATeachingCode() {
        assertThat(codes.candidate("DIT-PUNE", StaffCategory.TEACHING, 1)).isEqualTo("DIT-FAC-0001");
    }

    @Test
    @DisplayName("the number counts up, padded so codes sort the way they read")
    void padsTheSequence() {
        assertThat(codes.candidate("DIT-PUNE", StaffCategory.TEACHING, 42)).isEqualTo("DIT-FAC-0042");
        assertThat(codes.candidate("DIT-PUNE", StaffCategory.TEACHING, 1234)).isEqualTo("DIT-FAC-1234");
    }

    @Test
    @DisplayName("each kind of post has its own letters")
    void distinguishesTheCategories() {
        assertThat(codes.candidate("DIT", StaffCategory.NON_TEACHING, 1)).isEqualTo("DIT-NTS-0001");
        assertThat(codes.candidate("DIT", StaffCategory.ADMINISTRATIVE, 1)).isEqualTo("DIT-ADM-0001");
        assertThat(codes.candidate("DIT", StaffCategory.SUPPORT, 1)).isEqualTo("DIT-SUP-0001");
    }

    @Test
    @DisplayName("only the part of the institution code before the dash is used")
    void takesTheFirstSegmentOfTheInstitution() {
        assertThat(codes.candidate("MIT-WPU-PUNE", StaffCategory.TEACHING, 7)).isEqualTo("MIT-FAC-0007");
    }

    @Test
    @DisplayName("an institution with no usable code still produces something a person can read")
    void fallsBackWhenTheInstitutionHasNoCode() {
        assertThat(codes.candidate(null, StaffCategory.TEACHING, 1)).isEqualTo("STF-FAC-0001");
        assertThat(codes.candidate("", StaffCategory.TEACHING, 1)).isEqualTo("STF-FAC-0001");
    }

    @Test
    @DisplayName("a code is never longer than the column that holds it")
    void neverExceedsTheColumn() {
        String code = new StaffCodeGenerator(20, 20)
                .candidate("VERYLONGINSTITUTIONCODE", StaffCategory.TEACHING, 1);

        assertThat(code.length()).isLessThanOrEqualTo(30);
    }
}
