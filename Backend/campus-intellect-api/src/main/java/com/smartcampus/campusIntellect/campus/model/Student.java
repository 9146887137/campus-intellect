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
 * A student enrolled at the institution.
 *
 * <p>Belongs to a programme, not to a department: the department is reached through
 * {@link Program}, which is why the department's students are counted along that join rather than
 * from a column here.
 *
 * <p>The person's name is not here, for the same reason it is not on {@link Staff} - campus-core
 * owns users, and this table holds the enrolment.
 */
@Entity(name = "CampusStudent")
@Table(name = "STUDENT")
@Getter
@Setter
public class Student extends Base {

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

    /**
     * The national identity number, where the institution holds one.
     *
     * <p>Unique within the institution: it is what says two records are the same person, which
     * a name cannot. Never logged, and never shown beyond its last four digits.
     */
    @Column(name = "AADHAAR_NUMBER", length = 12)
    private String aadhaarNumber;

    /** The tax number. Older students have one; school leavers often do not. */
    @Column(name = "PAN_NUMBER", length = 10)
    private String panNumber;

    /** What the institution writes to, unique within it. */
    @Column(name = "PERSONAL_EMAIL", length = 255)
    private String personalEmail;

    /** What the institution rings, unique within it. */
    @Column(name = "PERSONAL_PHONE", length = 20)
    private String personalPhone;

    @Column(name = "ADMISSION_NUMBER", nullable = false, length = 30)
    private String admissionNumber;

    @Column(name = "ENROLLMENT_NUMBER", length = 40)
    private String enrollmentNumber;

    @Column(name = "ROLL_NUMBER", length = 30)
    private String rollNumber;

    @Column(name = "PROGRAM_ID", nullable = false)
    private Long programId;

    /** The intake group they joined, which is what a year of students is listed by. */
    @Column(name = "BATCH_ID", nullable = false)
    private Long batchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "ADMISSION_TYPE", nullable = false, length = 20)
    private AdmissionType admissionType = AdmissionType.REGULAR;

    /** Whether they live in the institution's accommodation. */
    @Column(name = "IS_HOSTELLER", nullable = false)
    private Boolean hosteller = Boolean.FALSE;

    @Column(name = "USES_TRANSPORT", nullable = false)
    private Boolean usesTransport = Boolean.FALSE;

    @Column(name = "CURRENT_YEAR_OF_STUDY", nullable = false)
    private Integer currentYearOfStudy;

    @Column(name = "ADMISSION_DATE", nullable = false)
    private LocalDate admissionDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    /*
     * A new student is provisional: they have a place and have not yet cleared
     * the documents and the first instalment. Nothing here makes somebody
     * active - that is a decision with its own step and its own history row.
     */
    private StudentStatus status = StudentStatus.PROVISIONAL;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
