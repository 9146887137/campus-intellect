package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionFunnelResponse;
import com.smartcampus.campusIntellect.campus.dto.ApplicationDecisionRequest;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;

/**
 * Applications for a place, and the steps they move through.
 *
 * <p>This service owns the stage. Every move is a method with the step before it as a
 * precondition - an application cannot be decided before it is submitted, cannot be offered a
 * place before it is selected, and cannot be enrolled before the offer is accepted. The offer
 * and enrolment services call the methods below rather than setting a stage themselves, so
 * there is one place that knows what order things happen in.
 *
 * <p>Nothing here creates a student. That is {@code EnrolmentService}, and it is reached only
 * from the end of this chain.
 */
public interface AdmissionApplicationService {

    /**
     * A page of applications of this institute.
     *
     * @param request          the FIQL filter, offset, limit and order
     * @param cyclePublicId    narrow to one intake; null for all
     * @param programPublicId  narrow to one programme; null for all
     * @return the page, which may be empty
     */
    PagedResponse<AdmissionApplicationResponse> search(FiqlSearchRequest request,
                                                       String cyclePublicId,
                                                       String programPublicId);

    /**
     * How many match, for the figure beside a list.
     *
     * @param request         the same filter
     * @param cyclePublicId   narrow to one intake; null for all
     * @param programPublicId narrow to one programme; null for all
     * @return the count
     */
    long count(FiqlSearchRequest request, String cyclePublicId, String programPublicId);

    /**
     * One application, with its live offer and what may be done to it next.
     *
     * @param publicId the identifier the API exposes
     * @return the application
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no application with that id
     */
    AdmissionApplicationResponse findByPublicId(String publicId);

    /**
     * Takes an application.
     *
     * <p>Into an open intake only: an application filed against a closed one would be a place
     * nobody is admitting to. It starts at FORM_STARTED, whatever the caller says.
     *
     * @param request what the caller sent
     * @return the application as stored
     */
    AdmissionApplicationResponse create(AdmissionApplicationRequest request);

    /**
     * Corrects an application that has not been decided.
     *
     * <p>After a decision the application is evidence of what was decided and on what, and
     * editing the figures behind a decision would make the decision unreadable.
     *
     * @param publicId the application
     * @param request  what the caller sent
     * @return the application as stored
     */
    AdmissionApplicationResponse update(String publicId, AdmissionApplicationRequest request);

    /**
     * Submits it for verification.
     *
     * <p>Needs the things a decision cannot be made without: a programme, and a way to reach
     * the applicant. Refused with the missing field named, rather than accepted and stuck.
     *
     * @param publicId the application
     * @return the application as stored
     */
    AdmissionApplicationResponse submit(String publicId);

    /**
     * Records the institution's decision.
     *
     * <p>Only on a submitted application, and the person and the moment come from the token and
     * the clock. A rejection must say why: it is the decision somebody will be asked to explain.
     *
     * @param publicId the application
     * @param request  the decision, the merit figures and the remarks
     * @return the application as stored
     */
    AdmissionApplicationResponse decide(String publicId, ApplicationDecisionRequest request);

    /**
     * Closes an application nobody is taking further.
     *
     * <p>Not a delete. An application that was withdrawn is part of how the intake went, and
     * the funnel counts it.
     *
     * @param publicId the application
     * @return the application as stored
     */
    AdmissionApplicationResponse withdraw(String publicId);

    /**
     * How an intake is going, counted by stage.
     *
     * @param cyclePublicId the intake; null for every application of this institute
     * @return the counts
     */
    AdmissionFunnelResponse funnel(String cyclePublicId);

    // ---- Steps the offer and enrolment services drive -----------------------

    /**
     * Moves a selected application to "offer issued".
     *
     * @param publicId the application
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if it has not been selected
     */
    void markOfferIssued(String publicId);

    /**
     * Moves it to "offer accepted".
     *
     * @param publicId the application
     */
    void markOfferAccepted(String publicId);

    /**
     * Closes it because the applicant turned the place down.
     *
     * @param publicId the application
     */
    void markOfferDeclined(String publicId);

    /**
     * Records that this application became a student.
     *
     * <p>Written in the same transaction as the student itself, and only once: the column is
     * unique in the database, so a second enrolment of the same application is refused there
     * even if something here let it through.
     *
     * @param publicId  the application
     * @param studentId the student it created
     */
    void markEnrolled(String publicId, Long studentId);

    /**
     * The database id behind a public one, for the services that hang rows off an application.
     *
     * @param publicId the identifier the API exposes
     * @return the database id
     */
    Long requireIdByPublicId(String publicId);
}
