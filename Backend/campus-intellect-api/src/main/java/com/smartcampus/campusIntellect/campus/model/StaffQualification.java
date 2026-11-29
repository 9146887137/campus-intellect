package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One qualification a member of staff holds.
 *
 * <p>Rows of their own rather than a column on the staff record, because people hold several
 * and an institution cares which: a department hiring an examiner wants the doctorate, not the
 * highest line of a text field.
 *
 * <p>Whether the certificate has been seen is recorded here with who saw it and when. That is
 * the institution's judgement of the evidence and is never written by the form that records
 * the qualification itself.
 */
@Entity(name = "CampusStaffQualification")
@Table(name = "STAFF_QUALIFICATION")
@Getter
@Setter
public class StaffQualification extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    /** STAFF.ID of whoever holds it. */
    @Column(name = "STAFF_ID", nullable = false)
    private Long staffId;

    /** BACHELOR, MASTER, MPHIL, PHD, DIPLOMA or CERTIFICATION. */
    @Column(name = "QUALIFICATION_LEVEL", nullable = false, length = 20)
    private String qualificationLevel;

    @Column(name = "DEGREE", length = 100)
    private String degree;

    @Column(name = "DISCIPLINE", length = 120)
    private String discipline;

    /** Where they studied. */
    @Column(name = "INSTITUTION_NAME", length = 200)
    private String institutionName;

    /** Who awarded it, where that differs from where they studied. */
    @Column(name = "UNIVERSITY_NAME", length = 200)
    private String universityName;

    @Column(name = "COMPLETION_YEAR")
    private Integer completionYear;

    @Column(name = "PERCENTAGE", precision = 5, scale = 2)
    private BigDecimal percentage;

    /** Whether the institution has seen the certificate. */
    @Column(name = "IS_VERIFIED", nullable = false)
    private Boolean verified = false;

    /** campus-core BASE_USER.USER_ID of whoever checked it. */
    @Column(name = "VERIFIED_BY")
    private Long verifiedBy;

    @Column(name = "VERIFIED_AT")
    private LocalDateTime verifiedAt;
}
