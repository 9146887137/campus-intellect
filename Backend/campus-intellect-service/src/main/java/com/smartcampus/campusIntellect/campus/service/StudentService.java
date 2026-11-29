package com.smartcampus.campusIntellect.campus.service;

import com.enttribe.core.generic.service.IBaseService;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.AddressRequest;
import com.smartcampus.campusIntellect.campus.dto.AddressResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentEducationRequest;
import com.smartcampus.campusIntellect.campus.dto.StudentEducationResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentStatusHistoryResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentStatusRequest;
import com.smartcampus.campusIntellect.campus.dto.StudentRequest;
import com.smartcampus.campusIntellect.campus.dto.StudentResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentSearchRequest;
import com.smartcampus.campusIntellect.campus.model.Student;
import com.smartcampus.campusIntellect.campus.model.StudentStatus;

import java.util.List;

/**
 * Students of the institute the caller belongs to.
 *
 * <p>Read-only for now. A student belongs to a programme, so every question about a department's
 * students is answered by going through its programmes first.
 */
public interface StudentService extends IBaseService<Long, Student> {

    /**
     * A page of students matching the filters.
     *
     * @param request the filters, sorting and page; may be null for the defaults
     * @return the page
     */
    PagedResponse<StudentResponse> search(StudentSearchRequest request);

    /**
     * How many match, without fetching them.
     *
     * @param request the filters; paging and sorting are ignored
     * @return the number matching
     */
    long count(StudentSearchRequest request);

    /**
     * One student of this institute.
     *
     * @param publicId the identifier the API exposes
     * @return the student
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no student with that id
     */
    StudentResponse findByPublicId(String publicId);

    /**
     * Enters a student the institution already has.
     *
     * <p>The other way in is admissions, and that is the way a new intake comes. This is for
     * the students who were already studying when the product was adopted, and for transfers
     * in from elsewhere - records with a history this system was not there for.
     *
     * <p>Refused when one of the identity numbers already belongs to somebody here. A register
     * being typed in is exactly where one person gets entered twice, and a duplicate student
     * becomes two attendance records, two sets of marks and two transcripts.
     *
     * @param request who they are and what they are studying
     * @return the student as stored
     * @throws com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException
     *         if an Aadhaar, PAN, email or phone number is already on another student here
     */
    StudentResponse create(StudentRequest request);

    /**
     * Corrects a student's record.
     *
     * <p>The same identity rules apply, minus the record being edited: a student keeping
     * their own Aadhaar is not a duplicate of themselves.
     *
     * @param publicId the student
     * @param request  what the caller sent
     * @return the student as stored
     */
    StudentResponse update(String publicId, StudentRequest request);

    /**
     * Moves a student from one state to another.
     *
     * <p>Deactivating somebody, putting them on hold, graduating them: each is the same
     * operation with a different destination, and each writes a line of history rather than
     * overwriting the last one. Reactivating is the same call with ACTIVE.
     *
     * @param publicId the student
     * @param request  where they are moving to, why, and from when
     * @return the student as stored
     */
    StudentResponse changeStatus(String publicId, StudentStatusRequest request);

    /**
     * How a student's state has changed, newest first.
     *
     * @param publicId the student
     * @return the trail, which always has at least the line written when they were enrolled
     */
    List<StudentStatusHistoryResponse> statusHistory(String publicId);

    /**
     * The next student code this institution would allot.
     *
     * <p>So the form can show it rather than leaving an administrator wondering what the
     * record will be called. Nothing is reserved: the code is free when proposed, and the
     * check on save is what settles it.
     *
     * @return the proposed code
     */
    CodeSuggestionResponse suggestStudentCode();

    /**
     * Where a student lives.
     *
     * @param publicId the student
     * @return their addresses, which may be empty
     */
    List<AddressResponse> addressesFor(String publicId);

    /**
     * Replaces where a student lives.
     *
     * <p>The whole list at once, because that is the only way a caller can say an address is
     * gone. Resolved coordinates survive an edit that did not move the address.
     *
     * @param publicId the student
     * @param requests the addresses to keep
     * @return their addresses as stored
     */
    List<AddressResponse> replaceAddresses(String publicId, List<AddressRequest> requests);

    /**
     * What a student studied before this institution.
     *
     * @param publicId the student
     * @return their qualifications, earliest first
     */
    List<StudentEducationResponse> educationFor(String publicId);

    /**
     * Replaces what a student studied before.
     *
     * <p>Whole list, same reason as addresses. A qualification somebody has already verified
     * keeps that verification when the row comes back unchanged: correcting a spelling should
     * not quietly un-verify a mark sheet an office has seen.
     *
     * @param publicId the student
     * @param requests the qualifications to keep
     * @return their qualifications as stored
     */
    List<StudentEducationResponse> replaceEducation(String publicId,
                                                     List<StudentEducationRequest> requests);

    /**
     * How many students are on a department's programmes, narrowed by state.
     *
     * @param departmentId the department's database id
     * @param status       only this state, or null for any
     * @return the number of students
     */
    long countForDepartment(Long departmentId, StudentStatus status);

    /**
     * Just enough of several students to name them elsewhere.
     *
     * <p>Lets a page of applications point at the students they became in one query rather
     * than one per row. Only this institute's students come back; an id belonging to another
     * is left out rather than refused, because the caller is listing, not asserting.
     *
     * @param ids the database ids wanted; may be empty
     * @return those of the ids this institute owns, which may be empty
     */
    /**
     * A student's database id, for a service that holds rows pointing at students.
     *
     * @param publicId the identifier the API exposes
     * @return the id, never null
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no such student
     */
    Long requireIdByPublicId(String publicId);

    java.util.Map<Long, com.smartcampus.campusIntellect.campus.dto.StudentRef> refsByIdForCaller(
            java.util.Collection<Long> ids);
}
