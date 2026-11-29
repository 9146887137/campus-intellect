package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferResponse;
import com.smartcampus.campusIntellect.campus.dto.OfferDeclineRequest;

import java.util.List;

/**
 * Places offered to applicants.
 *
 * <p>An offer is the institution's promise and the applicant's answer, and it is the only thing
 * that can be enrolled. It may only be issued against a selected application, and the database
 * keeps one live offer per application, so nobody can hold two places at once.
 *
 * <p>Expiry is a date, not a job: an offer past its date cannot be accepted, whether or not
 * anything has swept it.
 */
public interface AdmissionOfferService {

    /**
     * Every offer made on one application, newest first.
     *
     * @param applicationPublicId the application
     * @return the offers, which may be empty
     */
    List<AdmissionOfferResponse> forApplication(String applicationPublicId);

    /**
     * The offer that can still be answered, if there is one.
     *
     * @param applicationId the application's database id
     * @return the live offer, or null
     */
    AdmissionOfferResponse liveFor(Long applicationId);

    /**
     * Offers a place.
     *
     * <p>Against a selected application only, into a batch of the programme applied for, and
     * expiring after the intake's own offer validity. Moves the application to "offer issued"
     * in the same transaction.
     *
     * @param applicationPublicId the application
     * @param request             the batch, the kind of offer and any token amount
     * @return the offer as stored
     */
    AdmissionOfferResponse issue(String applicationPublicId, AdmissionOfferRequest request);

    /**
     * Records that the applicant took the place.
     *
     * @param applicationPublicId the application
     * @return the offer as stored
     */
    AdmissionOfferResponse accept(String applicationPublicId);

    /**
     * Records that the applicant turned it down, and closes the application.
     *
     * @param applicationPublicId the application
     * @param request             why, where they said
     * @return the offer as stored
     */
    AdmissionOfferResponse decline(String applicationPublicId, OfferDeclineRequest request);

    /**
     * The accepted offer behind an enrolment.
     *
     * <p>Used by the enrolment service, which may only create a student from one.
     *
     * @param applicationId the application's database id
     * @return the accepted offer
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if no offer on this application has been accepted
     */
    AcceptedPlace requireAcceptedPlace(Long applicationId);

    /**
     * The place an accepted offer promised.
     *
     * @param offerId   the offer
     * @param programId the programme promised
     * @param batchId   the batch promised
     */
    record AcceptedPlace(Long offerId, Long programId, Long batchId) {
    }
}
