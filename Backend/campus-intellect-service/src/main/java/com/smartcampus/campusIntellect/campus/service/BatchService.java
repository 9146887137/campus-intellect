package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.BatchRef;
import com.smartcampus.campusIntellect.campus.dto.BatchRequest;
import com.smartcampus.campusIntellect.campus.dto.BatchResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;

import java.util.List;

/**
 * The intake groups a programme takes.
 *
 * <p>A batch is the year group students join together: "B.Tech CSE 2026", "Class X 2025-26".
 * Everything that lists students lists them by batch, roll numbers are numbered within one, and
 * both ways into the product - an offer and a direct entry - have to name one. So a programme
 * with no batch cannot be admitted into, and this is where that is fixed.
 */
public interface BatchService {

    /**
     * The batches of this institute, newest intake first.
     *
     * <p>A list rather than a page: an institution has a handful per programme, and paging
     * that is machinery nobody needs.
     *
     * @param programPublicId narrow to one programme; null for all
     * @param activeOnly      true for the ones still running
     * @return the batches, which may be empty
     */
    List<BatchResponse> findAll(String programPublicId, boolean activeOnly);

    /**
     * One batch of this institute.
     *
     * @param publicId the identifier the API exposes
     * @return the batch
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no batch with that id
     */
    BatchResponse findByPublicId(String publicId);

    /**
     * A code this institution does not use yet, for a batch about to be opened.
     *
     * <p>Built from the programme and the admission year - {@code CSE-2026} - because that is
     * what a batch is called on a notice board, and counted up until one is free.
     *
     * @param programPublicId the programme the batch will take
     * @return the proposed code
     */
    CodeSuggestionResponse suggestCode(String programPublicId);

    /**
     * Opens an intake group.
     *
     * <p>Admitted into the academic year the institution is currently on, because that is what
     * "this year's intake" means and a second place to state it is a second place to be wrong.
     *
     * @param request what the caller sent
     * @return the batch as stored
     * @throws com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException
     *         if this institution already uses that code
     */
    BatchResponse create(BatchRequest request);

    /**
     * Edits a batch.
     *
     * <p>The programme is not among the fields that may change: moving a batch to another
     * programme would move every student in it, and that is a transfer rather than an edit.
     *
     * @param publicId the batch
     * @param request  what the caller sent
     * @return the batch as stored
     */
    BatchResponse update(String publicId, BatchRequest request);

    /**
     * Marks a batch finished.
     *
     * <p>Not a delete: the students who were in it, their marks and their attendance all point
     * here. A completed batch stops being offered when somebody is admitted, and stays
     * everywhere it is referred to.
     *
     * @param publicId the batch
     * @return the batch as stored
     */
    BatchResponse complete(String publicId);

    /**
     * Just enough of a batch to name it, by database id.
     *
     * <p>For the rows that store a batch id and want to print its name - an offer, a student
     * list - without reading the table themselves.
     *
     * @param batchId the database id
     * @return the batch, or null when this institute has no such batch
     */
    BatchRef refFor(Long batchId);

    /**
     * Names and codes for a set of batches, keyed by database id.
     *
     * <p>Lets a page of students name its batches in one query rather than one per row.
     *
     * @param ids the database ids wanted; may be empty
     * @return those of the ids this institute owns
     */
    java.util.Map<Long, BatchRef> refsByIdForCaller(java.util.Collection<Long> ids);

    /**
     * The database id behind a public one, for the services that put somebody in a batch.
     *
     * @param publicId the identifier the API exposes
     * @return the database id
     */
    Long requireIdByPublicId(String publicId);
}
