package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.model.Student;
import com.smartcampus.campusIntellect.campus.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link StudentIdentityGuard}.
 *
 * <p>This is the rule that keeps one person from becoming two students, and the two ways into
 * the product - admissions and direct entry - both lean on it. So the tests are about the
 * cases that actually produce duplicates: the same number typed with spaces, the same email in
 * a different case, and a record being edited without it clashing with itself.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentIdentityGuardTest {

    private static final Long INSTITUTION_ID = 1L;
    private static final String AADHAAR = "123412341234";

    @Mock
    private StudentRepository students;

    private StudentIdentityGuard guard;

    @BeforeEach
    void setUp() {
        guard = new StudentIdentityGuard(students);

        when(students.findByInstitutionIdAndAadhaarNumber(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        when(students.findByInstitutionIdAndPanNumber(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        when(students.findByInstitutionIdAndPersonalEmail(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        when(students.findByInstitutionIdAndPersonalPhone(anyLong(), anyString()))
                .thenReturn(Optional.empty());
    }

    private Student existing(Long id) {
        Student student = new Student();
        student.setId(id);
        student.setAdmissionNumber("DIT-STU-0031");
        return student;
    }

    private StudentIdentityGuard.Identity identity(String aadhaar, String pan,
                                                    String email, String phone) {
        return new StudentIdentityGuard.Identity(aadhaar, pan, email, phone).normalised();
    }

    // ---- How a number is read ----------------------------------------------

    @Test
    @DisplayName("reads an Aadhaar however it was typed")
    void normalisesAadhaar() {
        assertThat(identity("1234 1234 1234", null, null, null).aadhaar()).isEqualTo(AADHAAR);
        assertThat(identity("1234-1234-1234", null, null, null).aadhaar()).isEqualTo(AADHAAR);
    }

    @Test
    @DisplayName("reads a PAN and an email in one case, so two spellings are one person")
    void normalisesPanAndEmail() {
        StudentIdentityGuard.Identity identity =
                identity(null, "abcde1234f", "  Priya@Example.COM ", " +912212345678 ");

        assertThat(identity.pan()).isEqualTo("ABCDE1234F");
        assertThat(identity.email()).isEqualTo("priya@example.com");
        assertThat(identity.phone()).isEqualTo("+912212345678");
    }

    @Test
    @DisplayName("treats a blank number as no number rather than as an empty one")
    void blanksAreNothing() {
        StudentIdentityGuard.Identity identity = identity("   ", "", null, "");

        assertThat(identity.aadhaar()).isNull();
        assertThat(identity.pan()).isNull();
        assertThat(identity.phone()).isNull();
    }

    // ---- Whether it could be a number at all --------------------------------

    @Test
    @DisplayName("refuses an Aadhaar that is not twelve digits")
    void refusesAShortAadhaar() {
        assertThatThrownBy(() -> guard.refuseMalformed(identity("12341234", null, null, null)))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("twelve digits");
    }

    @Test
    @DisplayName("refuses a PAN that is not the Income Tax Department's shape")
    void refusesABadPan() {
        assertThatThrownBy(() -> guard.refuseMalformed(identity(null, "ABC1234FG", null, null)))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("ABCDE1234F");
    }

    // ---- Whether somebody else already has it -------------------------------

    @Test
    @DisplayName("refuses a second student under an Aadhaar already on record")
    void refusesADuplicateAadhaar() {
        when(students.findByInstitutionIdAndAadhaarNumber(INSTITUTION_ID, AADHAAR))
                .thenReturn(Optional.of(existing(9L)));

        assertThatThrownBy(() -> guard.refuseDuplicate(
                identity("1234 1234 1234", null, null, null), INSTITUTION_ID, null))
                .isInstanceOf(DuplicateResourceException.class)
                /* The admission number, so an administrator can open the record in front of
                   them, and only the last four digits of the Aadhaar. */
                .hasMessageContaining("DIT-STU-0031")
                .hasMessageContaining("1234")
                .matches(failure -> !failure.getMessage().contains(AADHAAR),
                        "the full Aadhaar is never in the message");
    }

    @Test
    @DisplayName("refuses a second student under an email already on record")
    void refusesADuplicateEmail() {
        when(students.findByInstitutionIdAndPersonalEmail(INSTITUTION_ID, "priya@example.com"))
                .thenReturn(Optional.of(existing(9L)));

        assertThatThrownBy(() -> guard.refuseDuplicate(
                identity(null, null, "PRIYA@example.com", null), INSTITUTION_ID, null))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("email");
    }

    @Test
    @DisplayName("lets a record keep its own numbers while it is edited")
    void aRecordIsNotADuplicateOfItself() {
        when(students.findByInstitutionIdAndAadhaarNumber(INSTITUTION_ID, AADHAAR))
                .thenReturn(Optional.of(existing(9L)));

        assertThatCode(() -> guard.refuseDuplicate(
                identity(AADHAAR, null, null, null), INSTITUTION_ID, 9L))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("accepts a record with no identity numbers at all")
    void acceptsARecordFromAnOldRegister() {
        /* A student being typed in from a paper register may have none of them. Refusing that
           would mean the institution could not bring its own students in. */
        assertThatCode(() -> guard.refuseDuplicate(
                identity(null, null, null, null), INSTITUTION_ID, null))
                .doesNotThrowAnyException();
    }
}
