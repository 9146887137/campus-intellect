package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.AdmissionLetterResponse;

/**
 * The letter that goes with one application.
 *
 * <p>Three letters, chosen by where the application has reached: an acknowledgement that the
 * form arrived, a provisional offer of a place, and a confirmation once the person is on the
 * rolls. Which one it is follows the record rather than a dropdown, because the stage is the
 * truth about what the institution has actually said so far.
 */
public interface AdmissionLetterService {

    /**
     * The letter for one application, rendered.
     *
     * @param applicationPublicId the application
     * @return the letter, its kind, and the stamp where the institution has committed
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no such application
     */
    AdmissionLetterResponse forApplication(String applicationPublicId);
}
