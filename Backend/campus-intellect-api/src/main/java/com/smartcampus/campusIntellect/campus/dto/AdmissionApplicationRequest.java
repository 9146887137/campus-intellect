package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.ApplicationSource;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * What taking an application needs.
 *
 * <p>The applicant's own details, because at this point there is nobody in campus-core to point
 * at: an applicant is not a member of the institution, and an account for everybody who ever
 * enquired is a security problem rather than a convenience. The person is created in core at
 * enrolment, from these fields.
 *
 * <p>Only the name and the intake are required here. A walk-in enquiry is taken at a desk with
 * half the form blank, and refusing it would push the institution back to paper; submission is
 * where the rest becomes required.
 */
@Getter
@Setter
public class AdmissionApplicationRequest {

    /** The intake being applied to. */
    @NotBlank(message = "cyclePublicId is required")
    @Size(max = 26, message = "cyclePublicId must be at most 26 characters")
    private String cyclePublicId;

    /** The programme applied for. Needed by the time it is submitted. */
    @Size(max = 26, message = "programPublicId must be at most 26 characters")
    private String programPublicId;

    @NotBlank(message = "applicantFirstName is required")
    @Size(max = 80, message = "applicantFirstName must be at most 80 characters")
    private String applicantFirstName;

    @Size(max = 80, message = "applicantLastName must be at most 80 characters")
    private String applicantLastName;

    @Email(message = "applicantEmail must be a valid address")
    @Size(max = 255, message = "applicantEmail must be at most 255 characters")
    private String applicantEmail;

    /** In international form, as the database's own constraint requires. */
    @Pattern(regexp = "^$|^\\+[1-9][0-9]{7,14}$",
            message = "applicantPhone must be in international form, such as +912212345678")
    private String applicantPhone;

    private LocalDate applicantDateOfBirth;

    @Size(max = 20, message = "applicantGender must be at most 20 characters")
    private String applicantGender;

    /**
     * The applicant's national identity number, where they gave one.
     *
     * <p>What tells the institution this is not somebody it already has. Checked against the
     * students on file as well as against the other applications in this intake, because an
     * applicant who is already a student is not a new admission.
     */
    @Pattern(regexp = "^$|^[0-9]{12}$",
            message = "applicantAadhaar must be twelve digits, without spaces")
    private String applicantAadhaar;

    @Pattern(regexp = "^$|^[A-Za-z]{5}[0-9]{4}[A-Za-z]$",
            message = "applicantPan must look like ABCDE1234F")
    private String applicantPan;

    /** How they reached the institution. Walk-in when it is left out. */
    private ApplicationSource source;

    @Size(max = 60, message = "entranceExamName must be at most 60 characters")
    private String entranceExamName;

    @Size(max = 40, message = "entranceRollNo must be at most 40 characters")
    private String entranceRollNo;

    private BigDecimal entranceScore;

    private Integer entranceRank;

    @Size(max = 30, message = "appliedQuota must be at most 30 characters")
    private String appliedQuota;
}
