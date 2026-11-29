package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.AdmissionType;
import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A student the institution already has, entered by an administrator.
 *
 * <p>The other way in is admissions, and it is the way a new intake comes: enquiry, offer,
 * acceptance, enrolment. This is for the students who were already studying when the product
 * was adopted, and for the occasional transfer - records that have a history the system was
 * not there for.
 *
 * <p>Which is why the identity numbers matter here more than anywhere else. A register being
 * typed in is exactly where the same person gets entered twice, and a duplicate student is two
 * attendance records, two sets of marks and eventually two transcripts. At least one of
 * Aadhaar, email or phone has to be given, and whichever are given must not already belong to
 * somebody else.
 */
@Getter
@Setter
public class StudentRequest {

    // ---- Who they are ------------------------------------------------------

    @NotBlank(message = "firstName is required")
    @Size(max = 80, message = "firstName must be at most 80 characters")
    private String firstName;

    @Size(max = 80, message = "lastName must be at most 80 characters")
    private String lastName;

    private LocalDate dateOfBirth;

    @Size(max = 20, message = "gender must be at most 20 characters")
    private String gender;

    /** Twelve digits. Unique within the institution. */
    @Pattern(regexp = "^$|^[0-9]{12}$",
            message = "aadhaarNumber must be twelve digits, without spaces")
    private String aadhaarNumber;

    /** Five letters, four digits, a letter. Unique within the institution. */
    @Pattern(regexp = "^$|^[A-Za-z]{5}[0-9]{4}[A-Za-z]$",
            message = "panNumber must look like ABCDE1234F")
    private String panNumber;

    @Email(message = "personalEmail must be a valid address")
    @Size(max = 255, message = "personalEmail must be at most 255 characters")
    private String personalEmail;

    @Pattern(regexp = "^$|^\\+[1-9][0-9]{7,14}$",
            message = "personalPhone must be in international form, such as +912212345678")
    private String personalPhone;

    // ---- What they are studying --------------------------------------------

    @NotBlank(message = "programPublicId is required")
    @Size(max = 26, message = "programPublicId must be at most 26 characters")
    private String programPublicId;

    @NotBlank(message = "batchPublicId is required")
    @Size(max = 26, message = "batchPublicId must be at most 26 characters")
    private String batchPublicId;

    /**
     * Which year of the programme they are in now.
     *
     * <p>Required, and often not one: a register being typed in is full of students half way
     * through, and defaulting them all to the first year would be wrong for most of them.
     */
    @NotNull(message = "currentYearOfStudy is required")
    @Min(value = 1, message = "currentYearOfStudy must be at least 1")
    @Max(value = 10, message = "currentYearOfStudy must be at most 10")
    private Integer currentYearOfStudy;

    // ---- How they came in ---------------------------------------------------

    /**
     * This product's own code for the student, such as {@code DIT-STU-0007}.
     *
     * <p>Allotted when it is left out, which is the usual case: it is this system's identifier
     * and the institution has no opinion about it. Accepted where a record is being brought in
     * from another system that already used one.
     */
    @Size(max = 30, message = "studentCode must be at most 30 characters")
    private String studentCode;

    /**
     * The institution's own registration number for the student.
     *
     * <p>Theirs, not this product's: somebody being entered from the institution's register
     * already has a number printed on their identity card, and allotting another would mean
     * two numbers for one person. Unique within the institution.
     */
    @Size(max = 40, message = "registrationNumber must be at most 40 characters")
    private String registrationNumber;

    /**
     * Their number within the batch, which is how a class list is ordered.
     *
     * <p>Allotted from the batch when it is left out, so a student added mid-year still
     * appears in the register in a sensible place.
     */
    @Size(max = 30, message = "rollNumber must be at most 30 characters")
    private String rollNumber;

    @NotNull(message = "admissionDate is required")
    private LocalDate admissionDate;

    /** Regular when it is left out. */
    private AdmissionType admissionType;

    /**
     * What they are now.
     *
     * <p>Active when it is left out: somebody being entered from the institution's own
     * register is studying there, which is not the same as somebody who has just taken a
     * place and whose documents are still being checked.
     */
    private StudentStatus status;

    private Boolean hosteller;

    private Boolean usesTransport;
}
