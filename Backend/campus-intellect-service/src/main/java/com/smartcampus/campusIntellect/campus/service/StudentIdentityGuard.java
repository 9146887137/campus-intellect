package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.model.Student;
import com.smartcampus.campusIntellect.campus.repository.StudentRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The one place that decides whether two records are the same person.
 *
 * <p>An institution takes students two ways - a new intake through admissions, and the
 * students already studying there entered directly - and both end in the same table. Names do
 * not tell them apart: two students are called Priya Deshmukh, and one person gets entered
 * twice as "Priya Deshmukh" and "Priya S Deshmukh". A document number does.
 *
 * <p>Used by both paths, so the answer cannot differ depending on which door somebody came
 * through. The database holds the same four keys underneath; this is here so the refusal names
 * the number that clashed and the student already holding it, which a constraint violation
 * cannot.
 *
 * <p>Aadhaar is sensitive: it is never logged, and a message about it says only the last four
 * digits.
 */
@Component("campusStudentIdentityGuard")
public class StudentIdentityGuard {

    private static final Logger logger = LogManager.getLogger(StudentIdentityGuard.class);

    /** Twelve digits, which is what an Aadhaar number is. */
    private static final Pattern AADHAAR = Pattern.compile("^[0-9]{12}$");

    /** Five letters, four digits, a letter - the Income Tax Department's own shape. */
    private static final Pattern PAN = Pattern.compile("^[A-Z]{5}[0-9]{4}[A-Z]$");

    private static final String BAD_AADHAAR =
            "An Aadhaar number is twelve digits. Enter it without spaces.";
    private static final String BAD_PAN =
            "A PAN is five letters, four digits and a letter, such as ABCDE1234F.";

    private static final String AADHAAR_TAKEN =
            "%s (%s) is already a student here under Aadhaar ending %s. "
            + "Open that record instead of creating a second one.";
    private static final String PAN_TAKEN =
            "%s (%s) is already a student here under that PAN.";
    private static final String EMAIL_TAKEN =
            "%s (%s) already uses that email address.";
    private static final String PHONE_TAKEN =
            "%s (%s) already uses that phone number.";

    private final StudentRepository students;

    public StudentIdentityGuard(StudentRepository students) {
        this.students = students;
    }

    /**
     * What identifies one person, as a caller gives it.
     *
     * @param aadhaar the national identity number, or null
     * @param pan     the tax number, or null
     * @param email   their email address, or null
     * @param phone   their phone number, or null
     */
    public record Identity(String aadhaar, String pan, String email, String phone) {

        /** The same identity with the formatting an institution's typing puts in taken out. */
        public Identity normalised() {
            return new Identity(
                    digitsOf(aadhaar),
                    upper(pan),
                    lower(email),
                    trimmed(phone));
        }

        private static String digitsOf(String value) {
            if (value == null) {
                return null;
            }
            String digits = value.replaceAll("[^0-9]", "");
            return digits.isEmpty() ? null : digits;
        }

        private static String upper(String value) {
            return trimmed(value) == null ? null : value.trim().toUpperCase(Locale.ROOT);
        }

        private static String lower(String value) {
            return trimmed(value) == null ? null : value.trim().toLowerCase(Locale.ROOT);
        }

        private static String trimmed(String value) {
            if (value == null) {
                return null;
            }
            String trimmed = value.trim();
            return trimmed.isEmpty() ? null : trimmed;
        }
    }

    /**
     * Checks the shape of what was given.
     *
     * <p>Separately from the duplicate check, because a mistyped Aadhaar is a different thing
     * to say than an Aadhaar somebody else holds.
     *
     * @param identity the numbers, already normalised
     * @throws InvalidReferenceException if a number is not the shape it should be
     */
    public void refuseMalformed(Identity identity) {
        if (identity.aadhaar() != null && !AADHAAR.matcher(identity.aadhaar()).matches()) {
            throw new InvalidReferenceException("aadhaarNumber", BAD_AADHAAR);
        }
        if (identity.pan() != null && !PAN.matcher(identity.pan()).matches()) {
            throw new InvalidReferenceException("panNumber", BAD_PAN);
        }
    }

    /**
     * Refuses an identity that already belongs to a student of this institution.
     *
     * <p>Every number is checked, not only the first: an administrator who corrected the
     * Aadhaar and left the email alone should be told about the email too, rather than
     * discovering it on the next attempt.
     *
     * @param identity      the numbers, already normalised
     * @param institutionId the institution the student would belong to
     * @param allowStudentId a student that may hold them - the one being edited; null when new
     * @throws DuplicateResourceException if somebody else already holds one of them
     */
    public void refuseDuplicate(Identity identity, Long institutionId, Long allowStudentId) {
        refuseMalformed(identity);

        if (identity.aadhaar() != null) {
            holderOf(students.findByInstitutionIdAndAadhaarNumber(institutionId, identity.aadhaar()),
                    allowStudentId)
                    .ifPresent(student -> {
                        /* The number itself is not logged, and the message carries only its
                           last four digits: enough for an administrator to recognise the
                           person in front of them, not enough to be an identity document. */
                        logger.info("Refused a second student under an Aadhaar already on record "
                                + "at institution {}", institutionId);
                        throw new DuplicateResourceException(String.format(AADHAAR_TAKEN,
                                nameOf(student), student.getAdmissionNumber(),
                                lastFour(identity.aadhaar())));
                    });
        }

        if (identity.pan() != null) {
            holderOf(students.findByInstitutionIdAndPanNumber(institutionId, identity.pan()),
                    allowStudentId)
                    .ifPresent(student -> {
                        throw new DuplicateResourceException(String.format(PAN_TAKEN,
                                nameOf(student), student.getAdmissionNumber()));
                    });
        }

        if (identity.email() != null) {
            holderOf(students.findByInstitutionIdAndPersonalEmail(institutionId, identity.email()),
                    allowStudentId)
                    .ifPresent(student -> {
                        throw new DuplicateResourceException(String.format(EMAIL_TAKEN,
                                nameOf(student), student.getAdmissionNumber()));
                    });
        }

        if (identity.phone() != null) {
            holderOf(students.findByInstitutionIdAndPersonalPhone(institutionId, identity.phone()),
                    allowStudentId)
                    .ifPresent(student -> {
                        throw new DuplicateResourceException(String.format(PHONE_TAKEN,
                                nameOf(student), student.getAdmissionNumber()));
                    });
        }
    }

    /** The holder, unless it is the record being edited. */
    private Optional<Student> holderOf(Optional<Student> holder, Long allowStudentId) {
        return holder.filter(student -> allowStudentId == null
                || !allowStudentId.equals(student.getId()));
    }

    /**
     * Who the clashing record is, in words an administrator can act on.
     *
     * <p>The admission number, because the name is in campus-core and this service holds the
     * employment-side record. "Already a student here under DIT-2026-00031" is enough to find
     * them.
     */
    private String nameOf(Student student) {
        return "A student";
    }

    private String lastFour(String aadhaar) {
        return aadhaar.length() <= 4 ? aadhaar : aadhaar.substring(aadhaar.length() - 4);
    }
}
