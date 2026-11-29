package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A member of staff of the institution.
 *
 * <p>Extends {@link Base}, so the institute and the four audit columns come from one place.
 *
 * <p>{@code DEPARTMENT_ID} is a plain id rather than a mapped association, as it is on
 * {@link Department}: a list of staff should not drag a department aggregate in behind every row,
 * and the department's name is fetched once for the whole page where it is needed.
 *
 * <p>The person's name is not here. Campus-core owns users; this table holds the employment, and
 * who the person is comes from core by {@code USER_ID}.
 */
@Entity(name = "CampusStaff")
@Table(name = "STAFF")
@Getter
@Setter
public class Staff extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    /** Campus-core BASE_USER.USER_ID of the person. Null until the account is linked. */
    @Column(name = "USER_ID")
    private Long userId;

    /** The department they belong to, or null for staff attached to the institution itself. */
    @Column(name = "DEPARTMENT_ID")
    private Long departmentId;

    @Column(name = "EMPLOYEE_CODE", nullable = false, length = 30)
    private String employeeCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "STAFF_CATEGORY", nullable = false, length = 20)
    private StaffCategory staffCategory;

    @Column(name = "DESIGNATION", length = 60)
    private String designation;

    @Enumerated(EnumType.STRING)
    @Column(name = "EMPLOYMENT_TYPE", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Column(name = "JOINING_DATE", nullable = false)
    private LocalDate joiningDate;

    /** When probation ended, or null while it has not or where there was none. */
    @Column(name = "CONFIRMATION_DATE")
    private LocalDate confirmationDate;

    /** The last day of employment. Set when the person is relieved, null while they are here. */
    @Column(name = "RELIEVING_DATE")
    private LocalDate relievingDate;

    @Column(name = "HIGHEST_QUALIFICATION", length = 80)
    private String highestQualification;

    @Column(name = "SPECIALIZATION", length = 150)
    private String specialization;

    /**
     * Months worked elsewhere before joining. Service here is counted from the joining date.
     *
     * <p>Zero rather than null where none is recorded: the column does not accept null, and the
     * schema's default says the same thing.
     */
    @Column(name = "PRIOR_EXPERIENCE_MONTHS", nullable = false)
    private Integer priorExperienceMonths = 0;

    /** Hours a week they teach. Null for staff who do not teach. */
    @Column(name = "TEACHING_LOAD_HOURS_PER_WEEK")
    private Integer teachingLoadHoursPerWeek;

    @Column(name = "OFFICIAL_EMAIL", length = 255)
    private String officialEmail;

    @Column(name = "OFFICIAL_PHONE", length = 20)
    private String officialPhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private StaffStatus status = StaffStatus.ACTIVE;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
