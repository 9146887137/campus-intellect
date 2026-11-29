package com.smartcampus.campusIntellect.campus.mapper;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferResponse;
import com.smartcampus.campusIntellect.campus.model.AdmissionApplication;
import com.smartcampus.campusIntellect.campus.model.AdmissionCycle;
import com.smartcampus.campusIntellect.campus.model.AdmissionOffer;
import com.smartcampus.campusIntellect.campus.model.ApplicationSource;
import com.smartcampus.campusIntellect.campus.model.OfferStatus;
import com.smartcampus.campusIntellect.campus.model.OfferType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Converts between the admission entities and the shapes the API speaks.
 *
 * <p>Kept out of the services so each of them reads as the steps of a process rather than as
 * field copying, and so the rule about what a request may set lives in one place: not the
 * institute, not the stage, not the decision, not the numbers the institution allots.
 */
@Component("campusAdmissionMapper")
public class AdmissionMapper {

    // ---- Cycles -------------------------------------------------------------

    /**
     * A new intake from a request.
     *
     * <p>The status is not taken from the caller. An intake opens through the act of opening
     * it, which is a separate call with its own checks; one that arrived open because a field
     * said so would be taking applications before anybody meant it to.
     */
    public AdmissionCycle toNewCycle(AdmissionCycleRequest request, Long academicYearId) {
        AdmissionCycle cycle = new AdmissionCycle();
        cycle.setAcademicYearId(academicYearId);
        applyCycleFields(cycle, request);
        return cycle;
    }

    public void applyCycleUpdate(AdmissionCycle cycle, AdmissionCycleRequest request) {
        applyCycleFields(cycle, request);
    }

    private void applyCycleFields(AdmissionCycle cycle, AdmissionCycleRequest request) {
        cycle.setCode(request.getCode());
        cycle.setName(request.getName());
        cycle.setOpensOn(request.getOpensOn());
        cycle.setClosesOn(request.getClosesOn());

        if (request.getApplicationFee() != null) {
            cycle.setApplicationFee(request.getApplicationFee());
        }
        if (request.getOfferValidityDays() != null) {
            cycle.setOfferValidityDays(request.getOfferValidityDays());
        }
        if (request.getOnline() != null) {
            cycle.setOnline(request.getOnline());
        }
    }

    public AdmissionCycleResponse toCycleResponse(AdmissionCycle cycle, long applications) {
        AdmissionCycleResponse response = new AdmissionCycleResponse();
        response.setPublicId(cycle.getPublicId());
        response.setCode(cycle.getCode());
        response.setName(cycle.getName());
        response.setOpensOn(cycle.getOpensOn());
        response.setClosesOn(cycle.getClosesOn());
        response.setApplicationFee(cycle.getApplicationFee());
        response.setCurrency(cycle.getCurrency());
        response.setOfferValidityDays(cycle.getOfferValidityDays());
        response.setOnline(cycle.getOnline());
        response.setStatus(cycle.getStatus());
        response.setApplications(applications);
        response.setRowVersion(cycle.getRowVersion());
        response.setCreator(cycle.getCreator());
        response.setCreatedTime(cycle.getCreatedTime());
        response.setLastModifier(cycle.getLastModifier());
        response.setModifiedTime(cycle.getModifiedTime());
        return response;
    }

    // ---- Applications -------------------------------------------------------

    /**
     * A new application from a request.
     *
     * <p>It starts at {@code FORM_STARTED} whatever the caller said. The stage is a record of
     * what has happened to it, and the first thing that has happened is that somebody opened
     * the form.
     */
    public AdmissionApplication toNewApplication(AdmissionApplicationRequest request,
                                                 Long cycleId, Long programId) {
        AdmissionApplication application = new AdmissionApplication();
        application.setCycleId(cycleId);
        applyApplicantFields(application, request, programId);
        application.setSource(request.getSource() != null ? request.getSource() : ApplicationSource.WALK_IN);
        return application;
    }

    /**
     * An edit to an application that has not been decided.
     *
     * <p>The intake is not among the fields: moving an application to another intake would
     * change what it was applying for and under which rules, and that is a new application.
     */
    public void applyApplicationUpdate(AdmissionApplication application,
                                       AdmissionApplicationRequest request, Long programId) {
        applyApplicantFields(application, request, programId);
        if (request.getSource() != null) {
            application.setSource(request.getSource());
        }
    }

    private void applyApplicantFields(AdmissionApplication application,
                                      AdmissionApplicationRequest request, Long programId) {
        application.setProgramId(programId);
        application.setApplicantFirstName(trimmed(request.getApplicantFirstName()));
        application.setApplicantLastName(trimmed(request.getApplicantLastName()));
        application.setApplicantEmail(trimmed(request.getApplicantEmail()));
        application.setApplicantPhone(trimmed(request.getApplicantPhone()));
        application.setApplicantDateOfBirth(request.getApplicantDateOfBirth());
        application.setApplicantGender(trimmed(request.getApplicantGender()));
        application.setEntranceExamName(trimmed(request.getEntranceExamName()));
        application.setEntranceRollNo(trimmed(request.getEntranceRollNo()));
        application.setEntranceScore(request.getEntranceScore());
        application.setEntranceRank(request.getEntranceRank());
        application.setAppliedQuota(trimmed(request.getAppliedQuota()));
        application.setApplicantAadhaar(digitsOf(request.getApplicantAadhaar()));
        application.setApplicantPan(upper(request.getApplicantPan()));
    }

    public AdmissionApplicationResponse toApplicationResponse(AdmissionApplication application) {
        AdmissionApplicationResponse response = new AdmissionApplicationResponse();
        response.setPublicId(application.getPublicId());
        response.setApplicationNumber(application.getApplicationNumber());

        response.setApplicantFirstName(application.getApplicantFirstName());
        response.setApplicantLastName(application.getApplicantLastName());
        response.setApplicantName(nameOf(application));
        response.setApplicantEmail(application.getApplicantEmail());
        response.setApplicantPhone(application.getApplicantPhone());
        response.setApplicantDateOfBirth(application.getApplicantDateOfBirth());
        response.setApplicantGender(application.getApplicantGender());
        response.setApplicantAadhaarLastFour(lastFour(application.getApplicantAadhaar()));
        response.setApplicantPan(application.getApplicantPan());

        response.setStage(application.getStage());
        response.setStatus(application.getStatus());
        response.setSource(application.getSource());

        response.setEntranceExamName(application.getEntranceExamName());
        response.setEntranceRollNo(application.getEntranceRollNo());
        response.setEntranceScore(application.getEntranceScore());
        response.setEntranceRank(application.getEntranceRank());
        response.setMeritScore(application.getMeritScore());
        response.setMeritRank(application.getMeritRank());
        response.setAppliedQuota(application.getAppliedQuota());

        response.setSubmittedAt(application.getSubmittedAt());
        response.setDecision(application.getDecision());
        response.setDecidedAt(application.getDecidedAt());
        response.setDecisionRemarks(application.getDecisionRemarks());

        response.setRowVersion(application.getRowVersion());
        response.setCreator(application.getCreator());
        response.setCreatedTime(application.getCreatedTime());
        response.setLastModifier(application.getLastModifier());
        response.setModifiedTime(application.getModifiedTime());
        return response;
    }

    /** Their name as one string, or the application number where nobody wrote one down. */
    private String nameOf(AdmissionApplication application) {
        String first = application.getApplicantFirstName() == null
                ? "" : application.getApplicantFirstName().trim();
        String last = application.getApplicantLastName() == null
                ? "" : application.getApplicantLastName().trim();
        String name = (first + " " + last).trim();
        return name.isEmpty() ? application.getApplicationNumber() : name;
    }

    // ---- Offers -------------------------------------------------------------

    public AdmissionOfferResponse toOfferResponse(AdmissionOffer offer) {
        AdmissionOfferResponse response = new AdmissionOfferResponse();
        response.setPublicId(offer.getPublicId());
        response.setOfferNumber(offer.getOfferNumber());
        response.setOfferType(offer.getOfferType() == null ? OfferType.PROVISIONAL : offer.getOfferType());
        response.setIssuedAt(offer.getIssuedAt());
        response.setExpiresAt(offer.getExpiresAt());
        response.setTokenAmount(offer.getTokenAmount());
        response.setStatus(offer.getStatus());
        response.setRespondedAt(offer.getRespondedAt());
        response.setDeclineReason(offer.getDeclineReason());
        response.setLive(isLive(offer));
        return response;
    }

    /**
     * Whether an offer can still be answered.
     *
     * <p>Worked out rather than stored: an offer does not become expired because somebody ran
     * a job, it becomes expired because the date passed, and a screen that showed otherwise
     * would be offering a button that cannot work.
     */
    private boolean isLive(AdmissionOffer offer) {
        return offer.getStatus() == OfferStatus.ISSUED
                && offer.getExpiresAt() != null
                && offer.getExpiresAt().isAfter(LocalDateTime.now());
    }

    /** An Aadhaar as the keys hold it: digits only, however it was typed. */
    private String digitsOf(String value) {
        if (value == null) {
            return null;
        }
        String digits = value.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? null : digits;
    }

    private String upper(String value) {
        String trimmed = trimmed(value);
        return trimmed == null ? null : trimmed.toUpperCase(java.util.Locale.ROOT);
    }

    /** All this API ever returns of an Aadhaar number. */
    private String lastFour(String aadhaar) {
        if (aadhaar == null || aadhaar.length() < 4) {
            return null;
        }
        return aadhaar.substring(aadhaar.length() - 4);
    }

    private String trimmed(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** Zero where no figure was given, so a total never depends on a null. */
    public BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
