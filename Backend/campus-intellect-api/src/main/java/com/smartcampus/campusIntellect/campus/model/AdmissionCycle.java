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

/**
 * One intake: the window in which an institution takes applications for a year.
 *
 * <p>Everything about an application hangs off it - which programmes are open, how long an
 * offer stands, what the form costs - so a second intake in the same year is a second cycle
 * rather than a set of exceptions scattered across applications.
 */
@Entity(name = "CampusAdmissionCycle")
@Table(name = "ADMISSION_CYCLE")
@Getter
@Setter
public class AdmissionCycle extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    /** The year being admitted to. */
    @Column(name = "ACADEMIC_YEAR_ID", nullable = false)
    private Long academicYearId;

    @Column(name = "CODE", nullable = false, length = 30)
    private String code;

    @Column(name = "NAME", nullable = false, length = 150)
    private String name;

    @Column(name = "OPENS_ON", nullable = false)
    private LocalDate opensOn;

    @Column(name = "CLOSES_ON", nullable = false)
    private LocalDate closesOn;

    @Column(name = "APPLICATION_FEE", nullable = false)
    private BigDecimal applicationFee = BigDecimal.ZERO;

    @Column(name = "CURRENCY", nullable = false, length = 3)
    private String currency = "INR";

    /**
     * How many days an offer from this cycle stands before it expires.
     *
     * <p>On the cycle rather than on each offer: an institution sets one answer for an intake,
     * and a per-offer figure would make two applicants' deadlines differ by who issued them.
     */
    @Column(name = "OFFER_VALIDITY_DAYS", nullable = false)
    private Integer offerValidityDays = 10;

    @Column(name = "IS_ONLINE", nullable = false)
    private Boolean online = Boolean.TRUE;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private AdmissionCycleStatus status = AdmissionCycleStatus.DRAFT;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
