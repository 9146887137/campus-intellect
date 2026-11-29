package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.AiSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentDraftRequest;

/**
 * What an assistant can offer about a department.
 *
 * <p>Suggestions only. Nothing here writes anything: a proposal is dropped into a form for
 * somebody to read, change or discard, and the record is saved by the same endpoint it always
 * was. That line matters - a model that can write to the database is a model that can be wrong
 * in the database.
 *
 * <p>Everything the model is told comes from the department's own record and its own figures.
 * Nothing else is sent, and no other institute's data is in reach.
 */
public interface DepartmentAiService {

    /**
     * A description for what a form currently holds.
     *
     * <p>Takes the draft rather than a saved record on purpose: the suggestion is wanted while
     * a department is being created, when nothing is saved, and while one is being edited, when
     * what matters is the name the person has just typed.
     *
     * @param draft what the form has; the name is required
     * @return the proposed text, for the form to show
     * @throws com.smartcampus.campusIntellect.campus.exception.AiUnavailableException
     *         if the assistant is switched off or did not answer
     */
    AiSuggestionResponse describeDraft(DepartmentDraftRequest draft);

    /**
     * A few sentences on how the department is doing, from its own figures.
     *
     * <p>The figures are already on the screen; this says what they add up to, which is the
     * part a reader has to work out for themselves otherwise.
     *
     * @param departmentPublicId the department
     * @return the proposed text
     */
    AiSuggestionResponse briefOnDepartment(String departmentPublicId);
}
