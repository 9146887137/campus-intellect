package com.smartcampus.campusIntellect.campus.service;

import com.enttribe.core.generic.service.IBaseService;
import com.smartcampus.campusIntellect.campus.dto.AccountInvitationResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.QualificationRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffQualificationResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffRelieveRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffRef;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffResponsibilityResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffTeachingResponse;
import com.smartcampus.campusIntellect.campus.model.Staff;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;

import java.util.List;

/**
 * The staff of the institute the caller belongs to.
 *
 * <p>Every method works inside one institute, taken from the signed-in user rather than from
 * anything a request carries. A record of another institute does not come back empty - it comes
 * back as a not-found, because the caller has no business knowing it exists.
 *
 * <p>Appointing somebody is two things at once: an employment record here and a person in
 * campus-core, which owns people. Both happen in {@link #create}, and the second is retryable
 * on its own through {@link #linkIdentity} when core could not be reached at the time.
 */
public interface StaffService extends IBaseService<Long, Staff> {

    /**
     * A page of staff matching a FIQL filter.
     *
     * @param request            the filter, sorting and page; may be null for the defaults
     * @param departmentPublicId narrows to one department, or null for all of them
     * @return the page, with the totals needed to render a pager
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidFilterException
     *         if the filter is malformed or names a field that may not be searched
     */
    PagedResponse<StaffResponse> search(FiqlSearchRequest request, String departmentPublicId);

    /**
     * How many match, without fetching them.
     *
     * @param request            the filter; paging and sorting are ignored
     * @param departmentPublicId narrows to one department, or null for all of them
     * @return the number matching
     */
    long count(FiqlSearchRequest request, String departmentPublicId);

    /**
     * One member of staff of this institute, with who they are read from campus-core.
     *
     * @param publicId the identifier the API exposes
     * @return the member of staff
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has nobody with that id
     */
    StaffResponse findByPublicId(String publicId);

    /**
     * Proposes an employee code this institute does not use.
     *
     * @param category the kind of post, which decides the middle part of the code
     * @return the first free candidate, with how many were tried before it
     */
    CodeSuggestionResponse suggestEmployeeCode(StaffCategory category);

    /**
     * Appoints somebody, and mirrors them into campus-core as a person with a role.
     *
     * <p>The employment is written first and committed whatever happens next: it is this
     * service's own record and the administrator has just entered it. If core cannot be reached
     * the appointment still stands, unlinked, and {@link #linkIdentity} completes it later.
     *
     * @param request the appointment
     * @return the member of staff as created, saying whether the identity was linked
     * @throws com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException
     *         if this institute already employs somebody under that code
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if the department is not this institute's, or the dates contradict each other
     */
    StaffResponse create(StaffRequest request);

    /**
     * Changes an appointment, and tells campus-core what changed about the person.
     *
     * @param publicId the identifier the API exposes
     * @param request  the new values
     * @return the member of staff as saved
     */
    StaffResponse update(String publicId, StaffRequest request);

    /**
     * Ends somebody's employment.
     *
     * <p>Not a delete. Their marks, their classes and their signature on documents point at
     * them, and those references have to keep resolving; the status and the relieving date are
     * what change.
     *
     * @param publicId the identifier the API exposes
     * @param request  how and when the employment ended
     * @return the member of staff as saved
     */
    StaffResponse relieve(String publicId, StaffRelieveRequest request);

    /**
     * Links an appointment to a campus-core person, or refreshes the link.
     *
     * <p>Safe to call repeatedly: core upserts on this service's own id, so a second call
     * resolves the same person rather than making another one.
     *
     * @param publicId the identifier the API exposes
     * @return the member of staff, now linked
     * @throws com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException
     *         if core still cannot be reached
     */
    StaffResponse linkIdentity(String publicId);

    /**
     * Gives somebody a sign-in account and invites them to set a password.
     *
     * <p>Campus-core does both: it owns the identity provider, and this service never holds a
     * credential for it. Nothing comes back but whether the invitation was sent - where the
     * platform has no email server it was not, the account still exists, and the person is told
     * another way.
     *
     * <p>Safe to call repeatedly: an account the person already has is reused rather than
     * replaced, so a second invitation is a second email, not a second identity.
     *
     * @param publicId the identifier the API exposes
     * @return what campus-core did
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if the appointment has no campus-core person behind it yet
     */
    AccountInvitationResponse inviteToSignIn(String publicId);

    /**
     * What one member of staff is teaching, and how that compares with their contract.
     *
     * @param publicId the identifier the API exposes
     * @return the assignments and the two figures a reader compares
     */
    StaffTeachingResponse teachingFor(String publicId);

    /**
     * The qualifications one member of staff holds.
     *
     * @param publicId the identifier the API exposes
     * @return their qualifications, most recent first; empty when none is recorded
     */
    List<StaffQualificationResponse> qualificationsFor(String publicId);

    /**
     * Replaces somebody's education history.
     *
     * <p>Sent whole, for the reason addresses are: a qualification that is absent from the list
     * has been removed, and a partial update cannot say that.
     *
     * <p>Whether a certificate has been seen is not part of the request. That is the
     * institution's judgement of evidence somebody checked, and a form that could assert it
     * would make the flag worth nothing.
     *
     * @param publicId the identifier the API exposes
     * @param requests the qualifications to keep; an empty list clears them
     * @return their qualifications as stored
     */
    List<StaffQualificationResponse> replaceQualifications(String publicId,
                                                            List<QualificationRequest> requests);

    /**
     * The posts one member of staff holds in departments.
     *
     * @param publicId the identifier the API exposes
     * @return their posts, current first; empty when they hold none
     */
    List<StaffResponsibilityResponse> responsibilitiesFor(String publicId);

    /**
     * The database id behind a public one, for a service that records a person on its own row.
     *
     * <p>The appointment of a head of department, the teacher on an offering: both store the
     * numeric id and neither owns the staff table. They ask here rather than reading it.
     *
     * @param publicId the identifier the API exposes
     * @return the database id
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute employs nobody with that id
     */
    Long requireIdByPublicId(String publicId);

    /**
     * Names and public ids for a set of staff, keyed by database id.
     *
     * <p>Lets a screen that holds staff ids - the head of each department, say - show who they
     * are in one query for the page rather than one per row.
     *
     * @param ids the database ids wanted; may be empty
     * @return those of the ids this institute employs, which may be empty
     */
    java.util.Map<Long, StaffRef> refsByIdForCaller(java.util.Collection<Long> ids);

    /**
     * How many staff a department has, narrowed by state and kind.
     *
     * <p>For the figures on a department's page. Separate from {@link #count} because the
     * caller there has a department id in hand, not a search request, and because counting is
     * all it wants.
     *
     * @param departmentId the department's database id
     * @param status       only this state, or null for any
     * @param category     only this kind of post, or null for any
     * @return the number of staff
     */
    long countForDepartment(Long departmentId, StaffStatus status, StaffCategory category);
}
