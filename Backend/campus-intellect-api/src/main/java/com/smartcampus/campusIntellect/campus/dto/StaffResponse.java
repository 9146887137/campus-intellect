package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.EmploymentType;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * One member of staff, as a list or a profile needs them.
 *
 * <p>Two sources, one shape. The employment comes from this service's own table; the person -
 * their name and how to reach them privately - comes from campus-core, which owns people. The
 * person's fields are filled in where core could be asked and left null where it could not, so
 * a list still renders when core is down, with the employment still correct.
 *
 * <p>Nothing here is a copy of core's data at rest: it is read per request and never written
 * back into this schema, which is what stops the two disagreeing.
 */
@Getter
@Setter
public class StaffResponse {

    private String publicId;

    // ---- The person, from campus-core ---------------------------------------------------

    /** campus-core BASE_USER.USER_ID, or null while no account has been linked. */
    private Long userId;

    /**
     * Whether this appointment has a campus-core identity behind it.
     *
     * <p>False means the employment was recorded but the person could not be mirrored into
     * core at the time - core was unreachable, usually. The appointment stands; the link can be
     * made afterwards with {@code POST /campus/staff/{publicId}/identity}.
     */
    private boolean identityLinked;

    /**
     * Whether this person can actually sign in.
     *
     * <p>Three answers, not two: true when campus-core has given them an account at the
     * identity provider, false when it has not, and null when nobody asked - a list does not
     * check, because that would be one call to core per row to decorate a column.
     */
    private Boolean canSignIn;

    private String firstName;
    private String lastName;

    /** First and last together, as core assembles it. Null when core could not be asked. */
    private String fullName;

    private String personalEmail;
    private String personalPhone;
    private LocalDate dateOfBirth;
    private String gender;

    /** Where their photograph is, from campus-core. Null when none has been recorded. */
    private String photoUrl;

    // ---- The employment, from this service ----------------------------------------------

    /** The department they belong to, by public id, or null when attached to the institution. */
    private String departmentPublicId;

    /** The department's name, resolved by the service so a list needs no second call. */
    private String departmentName;

    private String employeeCode;
    private StaffCategory staffCategory;
    private String designation;
    private EmploymentType employmentType;
    private LocalDate joiningDate;
    private LocalDate confirmationDate;
    private LocalDate relievingDate;
    private String highestQualification;
    private String specialization;
    private Integer priorExperienceMonths;
    private Integer teachingLoadHoursPerWeek;
    private String officialEmail;
    private String officialPhone;
    private StaffStatus status;

    /**
     * Where they live, as the institution records it.
     *
     * <p>Empty rather than null when none is recorded, and absent from list rows - a page of
     * twenty-five people does not need everybody's street.
     */
    private List<AddressResponse> addresses;

    /** The row's version, which an update must send back so a stale edit is refused. */
    private Long rowVersion;

    // ---- The record itself ----------------------------------------------------------------

    private Long creator;
    private String creatorName;
    private LocalDateTime createdTime;
    private Long lastModifier;
    private String lastModifierName;
    private LocalDateTime modifiedTime;
}
