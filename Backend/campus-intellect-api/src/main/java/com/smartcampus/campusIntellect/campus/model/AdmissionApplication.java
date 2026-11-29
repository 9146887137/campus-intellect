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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Somebody asking for a place.
 *
 * <p>The record that exists before a student does, and the only thing that can become one. Its
 * {@link ApplicationStage} is moved a step at a time by the service, and {@code enrolledStudentId}
 * is written in the same transaction as the student it created - so every student can be traced
 * back to the application behind them, and an application cannot quietly produce two.
 *
 * <p>The applicant's own details are here rather than in campus-core. An applicant is not a
 * member of the institution: giving everybody who enquires a platform account would be a
 * sign-in for every enquiry. The core person is created at enrolment, when they become one.
 */
@Entity(name = "CampusAdmissionApplication")
@Table(name = "ADMISSION_APPLICATION")
@Getter
@Setter
public class AdmissionApplication extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    @Column(name = "CYCLE_ID", nullable = false)
    private Long cycleId;

    /** The programme applied for. Null while it is still an enquiry. */
    @Column(name = "PROGRAM_ID")
    private Long programId;

    /** Their campus-core account, where they already had one. Usually null. */
    @Column(name = "APPLICANT_USER_ID")
    private Long applicantUserId;

    @Column(name = "APPLICANT_FIRST_NAME", length = 80)
    private String applicantFirstName;

    @Column(name = "APPLICANT_LAST_NAME", length = 80)
    private String applicantLastName;

    @Column(name = "APPLICANT_EMAIL", length = 255)
    private String applicantEmail;

    @Column(name = "APPLICANT_PHONE", length = 20)
    private String applicantPhone;

    @Column(name = "APPLICANT_DATE_OF_BIRTH")
    private LocalDate applicantDateOfBirth;

    @Column(name = "APPLICANT_GENDER", length = 20)
    private String applicantGender;

    /**
     * The applicant's national identity number.
     *
     * <p>Here as well as on the student because the duplicate is worth catching at the
     * counter: one person may not file two applications into the same intake, and an
     * applicant who is already a student of the institution is not a new admission.
     */
    @Column(name = "APPLICANT_AADHAAR", length = 12)
    private String applicantAadhaar;

    @Column(name = "APPLICANT_PAN", length = 10)
    private String applicantPan;

    @Column(name = "APPLICATION_NUMBER", nullable = false, length = 30)
    private String applicationNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "STAGE", nullable = false, length = 30)
    private ApplicationStage stage = ApplicationStage.FORM_STARTED;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.IN_PROGRESS;

    @Enumerated(EnumType.STRING)
    @Column(name = "SOURCE", nullable = false, length = 20)
    private ApplicationSource source = ApplicationSource.WALK_IN;

    @Column(name = "ENTRANCE_EXAM_NAME", length = 60)
    private String entranceExamName;

    @Column(name = "ENTRANCE_ROLL_NO", length = 40)
    private String entranceRollNo;

    @Column(name = "ENTRANCE_SCORE")
    private BigDecimal entranceScore;

    @Column(name = "ENTRANCE_RANK")
    private Integer entranceRank;

    /** What the institution scored them, which is what the merit list is ordered by. */
    @Column(name = "MERIT_SCORE")
    private BigDecimal meritScore;

    @Column(name = "MERIT_RANK")
    private Integer meritRank;

    @Column(name = "APPLIED_QUOTA", length = 30)
    private String appliedQuota;

    @Column(name = "SUBMITTED_AT")
    private LocalDateTime submittedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "DECISION", length = 20)
    private ApplicationDecision decision;

    @Column(name = "DECIDED_AT")
    private LocalDateTime decidedAt;

    /** The campus-core user who decided, from their token. */
    @Column(name = "DECIDED_BY")
    private Long decidedBy;

    @Column(name = "DECISION_REMARKS", length = 1000)
    private String decisionRemarks;

    /**
     * The student this application became.
     *
     * <p>Unique in the database, and written only by the enrolment step. It is the join that
     * proves a student came from an application rather than from somebody's keyboard.
     */
    @Column(name = "ENROLLED_STUDENT_ID")
    private Long enrolledStudentId;

    @Column(name = "ASSIGNED_TO_STAFF_ID")
    private Long assignedToStaffId;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
