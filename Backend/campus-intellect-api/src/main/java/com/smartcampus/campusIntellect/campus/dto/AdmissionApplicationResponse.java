package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.ApplicationDecision;
import com.smartcampus.campusIntellect.campus.model.ApplicationSource;
import com.smartcampus.campusIntellect.campus.model.ApplicationStage;
import com.smartcampus.campusIntellect.campus.model.ApplicationStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * One application, as a screen shows it.
 *
 * <p>Carries what can be done to it next, worked out by the server from the stage it is in.
 * A screen that decided for itself which buttons to draw would be a second copy of the rules,
 * and the two would disagree the first time one changed.
 */
@Getter
@Setter
public class AdmissionApplicationResponse {

    private String publicId;
    private String applicationNumber;

    private String cyclePublicId;
    private String cycleName;

    private String programPublicId;
    private String programName;

    private String applicantFirstName;
    private String applicantLastName;

    /** The two names together, so a list need not join them itself. */
    private String applicantName;

    private String applicantEmail;
    private String applicantPhone;
    private LocalDate applicantDateOfBirth;
    private String applicantGender;

    /** The last four digits of their Aadhaar, and nothing more. */
    private String applicantAadhaarLastFour;

    private String applicantPan;

    private ApplicationStage stage;
    private ApplicationStatus status;
    private ApplicationSource source;

    private String entranceExamName;
    private String entranceRollNo;
    private BigDecimal entranceScore;
    private Integer entranceRank;
    private BigDecimal meritScore;
    private Integer meritRank;
    private String appliedQuota;

    private LocalDateTime submittedAt;

    private ApplicationDecision decision;
    private LocalDateTime decidedAt;
    private String decidedByName;
    private String decisionRemarks;

    /** The student this became, once it has been enrolled. */
    private String enrolledStudentPublicId;
    private String admissionNumber;

    /** The offer that can still be answered, where there is one. */
    private AdmissionOfferResponse offer;

    /**
     * What may be done to it now: SUBMIT, DECIDE, ISSUE_OFFER, ACCEPT_OFFER, DECLINE_OFFER,
     * ENROL, WITHDRAW.
     *
     * <p>From the server, because the server is where the rule lives.
     */
    private List<String> allowedActions;

    private Long rowVersion;
    private Long creator;
    private String creatorName;
    private LocalDateTime createdTime;
    private Long lastModifier;
    private String lastModifierName;
    private LocalDateTime modifiedTime;
}
