package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleRef;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleRequest;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleResponse;

import java.util.List;

/**
 * The intakes an institution runs.
 *
 * <p>An intake is the window applications are taken in, and everything about an application
 * hangs off it: which year it admits to, how long an offer stands, what the form costs. It has
 * its own small life - drafted, opened, closed - and an application may only be filed into an
 * open one.
 */
public interface AdmissionCycleService {

    /**
     * Every intake this institute has, newest first.
     *
     * <p>A list rather than a page: an institution runs one or two intakes a year, and paging
     * a list that short is machinery nobody needs.
     *
     * @param openOnly true for the ones taking applications now
     * @return the intakes, which may be empty
     */
    List<AdmissionCycleResponse> findAll(boolean openOnly);

    /**
     * One intake of this institute.
     *
     * @param publicId the identifier the API exposes
     * @return the intake
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no intake with that id
     */
    AdmissionCycleResponse findByPublicId(String publicId);

    /**
     * Opens a new intake, in draft.
     *
     * <p>Drafted rather than open: the programmes and seats are set up after it exists, and an
     * intake that started taking applications the moment it was created would take them before
     * anybody had said what was on offer.
     *
     * @param request what the caller sent
     * @return the intake as stored
     */
    AdmissionCycleResponse create(AdmissionCycleRequest request);

    /**
     * Edits an intake.
     *
     * @param publicId the intake
     * @param request  what the caller sent
     * @return the intake as stored
     */
    AdmissionCycleResponse update(String publicId, AdmissionCycleRequest request);

    /**
     * Starts or stops taking applications.
     *
     * <p>Closing does not touch the applications already in it: they carry on through
     * verification, offers and enrolment, which is what closing an intake means in practice.
     *
     * @param publicId the intake
     * @param open     true to open it, false to close it
     * @return the intake as stored
     */
    AdmissionCycleResponse setOpen(String publicId, boolean open);

    /**
     * The database id behind a public one, for the services that file rows against an intake.
     *
     * @param publicId the identifier the API exposes
     * @return the database id
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no intake with that id
     */
    Long requireIdByPublicId(String publicId);

    /**
     * Names and codes for a set of intakes, keyed by database id.
     *
     * <p>Lets a page of applications name its intakes in one query rather than one per row,
     * and gives the application service the code it numbers new applications from.
     *
     * @param ids the database ids wanted; may be empty
     * @return those of the ids this institute owns, which may be empty
     */
    java.util.Map<Long, AdmissionCycleRef> refsByIdForCaller(java.util.Collection<Long> ids);

    /**
     * A code and a name this institution does not use yet, for a new intake.
     *
     * <p>Proposed, not reserved: the code is free at the moment it is asked for, and the
     * duplicate check on save is what makes it final. Nothing is written here, so a person who
     * opens the dialog and changes their mind has not consumed a number.
     *
     * @return the suggestion, and how many were already taken
     * @throws com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException
     *         if every candidate for this year is taken
     */
    CodeSuggestionResponse suggestCode();

    /**
     * How long an offer from an intake stands, in days.
     *
     * @param cycleId the intake's database id
     * @return the validity in days
     */
    int offerValidityDaysFor(Long cycleId);

    /**
     * Whether an intake is open to new applications.
     *
     * @param cycleId the intake's database id
     * @return true when applications may be filed into it
     */
    boolean isOpen(Long cycleId);
}
