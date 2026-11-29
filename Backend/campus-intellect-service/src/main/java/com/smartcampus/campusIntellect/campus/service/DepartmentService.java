package com.smartcampus.campusIntellect.campus.service;

import com.enttribe.core.generic.service.IBaseService;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRef;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.model.Department;

/**
 * Departments of the institute the caller belongs to.
 *
 * <p>Extends campus-core's {@link IBaseService} for the plain entity CRUD, and adds the
 * operations the API actually exposes, which work in DTOs and are scoped to the caller's
 * institute.
 *
 * <p>No method takes an institute: it comes from the access token by way of campus-core, so no
 * caller can read or write another institution's departments by changing a parameter.
 */
public interface DepartmentService extends IBaseService<Long, Department> {

    /**
     * A page of departments matching a FIQL filter.
     *
     * <p>The generic search: one filter language across every list, so a caller that can search
     * departments can search staff without learning a second set of parameters.
     *
     * <p>The institute is applied here, not sent: no filter may name it.
     *
     * @param request the filter, window and order; may be null for the defaults
     * @return the page
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidFilterException
     *         if the filter is not valid FIQL or names a field this list does not offer
     */
    PagedResponse<DepartmentResponse> search(FiqlSearchRequest request);

    /**
     * How many departments match a FIQL filter, without fetching them.
     *
     * @param request the filter; the window and order are ignored
     * @return the number matching
     */
    long count(FiqlSearchRequest request);

    /**
     * One department of this institute.
     *
     * @param publicId the identifier the API exposes
     * @return the department
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    DepartmentResponse findByPublicId(String publicId);

    /**
     * A code this institute does not use yet, for a department about to be created.
     *
     * <p>Built from the institution and the name - {@code DIT-CSE-01} - and checked against the
     * live departments of the institute, counting up until one is free. Retired departments do
     * not block a code: the database releases it when a department is retired, and so does this.
     *
     * <p>Not reserved. The code is free at the moment it is proposed; the usual duplicate check
     * on save is what makes it final.
     *
     * @param name what the department will be called
     * @return the proposed code
     */
    CodeSuggestionResponse suggestCode(String name);

    /**
     * Creates a department.
     *
     * @param request the details
     * @return the department as stored, with its new public id
     * @throws com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException
     *         if the institute already uses that code
     */
    DepartmentResponse create(DepartmentRequest request);

    /**
     * Updates a department.
     *
     * @param publicId the department to change
     * @param request  the new details
     * @return the department as stored
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     * @throws com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException
     *         if the new code is already used by another department
     */
    DepartmentResponse update(String publicId, DepartmentRequest request);

    /**
     * Retires a department.
     *
     * <p>A soft delete. Programmes, staff and students reference departments, and those
     * references have to keep resolving, so the row stays and stops appearing in lists.
     *
     * @param publicId the department to retire
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    void deleteByPublicId(String publicId);

    /**
     * The database id behind a public one, for a service that filters by department.
     *
     * <p>Staff, programmes and courses all take a {@code departmentPublicId} filter and all store
     * the numeric id. They ask here rather than reading the department table themselves: the rows
     * have one owner, and that is this service.
     *
     * @param publicId the identifier the API exposes; null or blank means no department was named
     * @return the database id, or null when nothing was named
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if this institute has no live department with that id
     */
    Long requireIdByPublicId(String publicId);

    /**
     * Records who heads a department.
     *
     * <p>Only the appointment service calls this, and only inside the transaction that writes
     * the appointment itself. The column is a cache of "the live HOD row" kept so a list of
     * departments need not join a history table to print a name; two writers would be two
     * answers to the same question.
     *
     * @param departmentPublicId the department
     * @param staffId            the member of staff now heading it, or null to vacate the post
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no live department with that id
     */
    void recordHead(String departmentPublicId, Long staffId);

    /**
     * Names and public ids for a set of departments, keyed by database id.
     *
     * <p>Lets a list of staff or courses show which department each row belongs to in one query
     * for the page, rather than one per row.
     *
     * @param ids the database ids wanted; may be empty
     * @return those of the ids this institute owns, which may be empty
     */
    java.util.Map<Long, DepartmentRef> refsByIdForCaller(java.util.Collection<Long> ids);
}
