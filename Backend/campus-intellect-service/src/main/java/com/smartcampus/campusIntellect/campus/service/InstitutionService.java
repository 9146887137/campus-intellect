package com.smartcampus.campusIntellect.campus.service;

import com.enttribe.core.generic.service.IBaseService;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.model.Institution;

import java.util.List;

/**
 * Institutions of the tenant the caller belongs to.
 *
 * <p>Extends campus-core's {@link IBaseService} like every other service here, though the rows
 * are synced from the identity registry and this service only reads them.
 *
 * <p>No method takes a tenant: it comes from the access token by way of campus-core.
 */
public interface InstitutionService extends IBaseService<Long, Institution> {

    /**
     * The caller's active institutions, by name.
     *
     * <p>Only the active ones: these are offered as choices, and filing a new record under a
     * closed institution is never right.
     *
     * @return the active institutions, which may be empty
     */
    List<InstitutionResponse> findAllActive();

    /**
     * The institution a new record belongs to, settled from the signed-in user.
     *
     * <p>This is what replaces asking. A person works at one institute, and every row they
     * create belongs to it; letting a payload name an institution would be both a question
     * nobody can answer better than the server and a way to write into somebody else's data.
     *
     * <p>An institute with several active institutions has no single answer, and guessing one
     * would file records in the wrong place. That is reported rather than guessed.
     *
     * @return the registry id of the caller's institution
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if the caller's institute has no active institution, or more than one
     */
    Long resolveForCaller();

    /**
     * The institution the caller works in.
     *
     * <p>The same rule as {@link #resolveForCaller}, but the whole record: a code generator
     * needs the institution's own code, not its id.
     *
     * @return the caller's institution
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if the caller's institute has no active institution, or more than one
     */
    InstitutionResponse requireCurrent();
}
