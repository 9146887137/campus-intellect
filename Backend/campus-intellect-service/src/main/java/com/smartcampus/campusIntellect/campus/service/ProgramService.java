package com.smartcampus.campusIntellect.campus.service;

import com.enttribe.core.generic.service.IBaseService;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramRef;
import com.smartcampus.campusIntellect.campus.dto.ProgramRequest;
import com.smartcampus.campusIntellect.campus.dto.ProgramResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramSearchRequest;
import com.smartcampus.campusIntellect.campus.model.Program;
import com.smartcampus.campusIntellect.campus.model.ProgramStatus;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Programmes of the institute the caller belongs to.
 *
 * <p>Read-only for now. Besides the list the interface shows, this is where other services come
 * for the department-to-programme link: students hang off programmes, so a department's students
 * can only be found by going through here.
 */
public interface ProgramService extends IBaseService<Long, Program> {

    /**
     * A page of programmes matching the filters.
     *
     * @param request the filters, sorting and page; may be null for the defaults
     * @return the page
     */
    PagedResponse<ProgramResponse> search(ProgramSearchRequest request);

    /**
     * How many match, without fetching them.
     *
     * @param request the filters; paging and sorting are ignored
     * @return the number matching
     */
    long count(ProgramSearchRequest request);

    /**
     * One programme of this institute.
     *
     * @param publicId the identifier the API exposes
     * @return the programme
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live programme with that id
     */
    ProgramResponse findByPublicId(String publicId);

    /**
     * The database ids of a department's live programmes.
     *
     * <p>What {@code StudentService} needs in order to answer "the students of this department",
     * and what the department's figures are counted over.
     *
     * @param departmentId the department's database id
     * @return the programme ids, which may be empty
     */
    List<Long> idsForDepartment(Long departmentId);

    /**
     * Opens a programme in a department.
     *
     * <p>"Programme" is the general word: a degree in a college, a class in a school, a trade
     * in a polytechnic, a course in a coaching institute. What they have in common is that
     * students are admitted to one, which is why a student cannot be entered without naming
     * the programme they are in.
     *
     * @param request what the caller sent
     * @return the programme as stored
     * @throws com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException
     *         if this institute already uses that code
     */
    ProgramResponse create(ProgramRequest request);

    /**
     * Edits a programme.
     *
     * @param publicId the programme
     * @param request  what the caller sent
     * @return the programme as stored
     */
    ProgramResponse update(String publicId, ProgramRequest request);

    /**
     * Retires a programme.
     *
     * <p>Soft, like a department: the students who took it, the courses under it and the
     * results against it all still point here, and a row that disappeared would take their
     * meaning with it.
     *
     * @param publicId the programme
     */
    void retire(String publicId);

    /**
     * The database id behind a public one.
     *
     * <p>For a service that filters by programme and stores the numeric id. Strict: a programme
     * this institute does not have is a mistake in the request, not an empty list.
     *
     * @param publicId the identifier the API exposes
     * @return the database id
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live programme with that id
     */
    Long requireIdByPublicId(String publicId);

    /**
     * Names and public ids for a set of programmes, keyed by database id.
     *
     * @param ids the database ids wanted; may be empty
     * @return those of the ids this institute owns
     */
    Map<Long, ProgramRef> refsByIdForCaller(Collection<Long> ids);

    /**
     * How many programmes a department runs, narrowed by state.
     *
     * @param departmentId the department's database id
     * @param status       only this state, or null for any
     * @return the number of programmes
     */
    long countForDepartment(Long departmentId, ProgramStatus status);
}
