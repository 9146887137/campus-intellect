package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.EmploymentType;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;

/**
 * What a caller sends to appoint a member of staff, or to change their record.
 *
 * <p>Two things in one request, because they are one act. The person - name, date of birth,
 * gender, how to reach them - belongs to campus-core, which owns people across the platform.
 * The employment - code, department, post, terms, dates - belongs here. Asking an administrator
 * to create a user in one place and an appointment in another would be asking them to do the
 * integration by hand.
 *
 * <p>Neither the institute nor the institution appears. Both come from the signed-in user, so
 * there is no field through which a caller could appoint somebody at an institute they do not
 * work at.
 */
@Getter
@Setter
public class StaffRequest {

    // ---- The person, mirrored into campus-core ------------------------------------------

    @NotBlank(message = "firstName is required")
    @Size(max = 100, message = "firstName must be at most 100 characters")
    private String firstName;

    @Size(max = 100, message = "middleName must be at most 100 characters")
    private String middleName;

    @NotBlank(message = "lastName is required")
    @Size(max = 100, message = "lastName must be at most 100 characters")
    private String lastName;

    /** Must be in the past: a member of staff born tomorrow is a typing mistake. */
    @Past(message = "dateOfBirth must be in the past")
    private LocalDate dateOfBirth;

    /** MALE, FEMALE or OTHER, as campus-core records it. */
    @Pattern(regexp = "^(MALE|FEMALE|OTHER)$", message = "gender must be MALE, FEMALE or OTHER")
    private String gender;

    /**
     * The person's own address, as against the institution's.
     *
     * <p>Kept in core with the person, not here: it follows them between posts, and a copy in
     * this table would be the one nobody remembers to update.
     */
    @Email(message = "personalEmail must be a valid address")
    @Size(max = 255, message = "personalEmail must be at most 255 characters")
    private String personalEmail;

    @Size(max = 20, message = "personalPhone must be at most 20 characters")
    private String personalPhone;

    /**
     * Where their photograph is.
     *
     * <p>A link rather than the image: the picture lives wherever the institution keeps its
     * files, and campus-core stores the address of it so every product shows the same face.
     */
    @Size(max = 500, message = "photoUrl must be at most 500 characters")
    private String photoUrl;

    // ---- The employment, kept here ------------------------------------------------------

    /**
     * The department they belong to, by public identifier. Optional.
     *
     * <p>Absent for staff attached to the institution itself rather than to a department. The
     * service resolves it against the caller's own institute and refuses one that is not there.
     */
    @Size(max = 26, message = "departmentPublicId must be at most 26 characters")
    private String departmentPublicId;

    /**
     * Employee code, unique per institute.
     *
     * <p>Upper-case letters, digits and dashes only: it is printed on identity cards and used
     * in file names, and punctuation makes both ambiguous. {@code GET /campus/staff/code-suggestion}
     * proposes one that is free.
     */
    @NotBlank(message = "employeeCode is required")
    @Size(max = 30, message = "employeeCode must be at most 30 characters")
    @Pattern(regexp = "^[A-Z0-9-]+$",
             message = "employeeCode may contain only upper-case letters, digits and dashes")
    private String employeeCode;

    @NotNull(message = "staffCategory is required")
    private StaffCategory staffCategory;

    @NotBlank(message = "designation is required")
    @Size(max = 60, message = "designation must be at most 60 characters")
    private String designation;

    @NotNull(message = "employmentType is required")
    private EmploymentType employmentType;

    @NotNull(message = "joiningDate is required")
    private LocalDate joiningDate;

    /** When probation ended. Must not be before the joining date; the service checks that. */
    private LocalDate confirmationDate;

    @Size(max = 80, message = "highestQualification must be at most 80 characters")
    private String highestQualification;

    @Size(max = 150, message = "specialization must be at most 150 characters")
    private String specialization;

    /** Months worked elsewhere before joining. Service here is counted from the joining date. */
    @Min(value = 0, message = "priorExperienceMonths cannot be negative")
    @Max(value = 900, message = "priorExperienceMonths must be at most 900")
    private Integer priorExperienceMonths;

    /**
     * Contracted teaching hours a week.
     *
     * <p>Null for staff who do not teach. The ceiling matches the column, which is a single
     * byte, and no timetable puts one person in front of a class for more than that.
     */
    @Min(value = 0, message = "teachingLoadHoursPerWeek cannot be negative")
    @Max(value = 60, message = "teachingLoadHoursPerWeek must be at most 60")
    private Integer teachingLoadHoursPerWeek;

    @Email(message = "officialEmail must be a valid address")
    @Size(max = 255, message = "officialEmail must be at most 255 characters")
    private String officialEmail;

    @Size(max = 20, message = "officialPhone must be at most 20 characters")
    private String officialPhone;

    /**
     * Where they live.
     *
     * <p>Sent whole: an address that is absent from the list has been removed. Omitting the
     * field entirely leaves what is on file alone, which is what an edit of something else
     * does.
     */
    @Valid
    private List<AddressRequest> addresses;

    /**
     * What they studied.
     *
     * <p>Sent whole, like the addresses: a qualification absent from the list has been
     * removed. Omitting the field leaves what is on file alone.
     */
    @Valid
    private List<QualificationRequest> qualifications;

    /**
     * Where they stand with the institution. Defaults to ACTIVE on an appointment.
     *
     * <p>Leaving is not done here: a status that ends the employment needs a relieving date
     * with it, which is what {@code POST /campus/staff/{publicId}/relieve} is for.
     */
    private StaffStatus status;
}
