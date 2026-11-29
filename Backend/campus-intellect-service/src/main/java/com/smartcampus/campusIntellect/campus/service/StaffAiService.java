package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.StaffExpertiseResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceSummaryResponse;

/**
 * What the assistant makes of somebody's teaching record.
 *
 * <p>Separate from {@code StaffPerformanceService} on purpose: that one reports figures, this
 * one offers a reading of them. A reader should be able to tell which is which, and a screen
 * that mixes a measurement with an opinion teaches people to distrust both.
 */
public interface StaffAiService {

    /**
     * Reads a teacher's record and says what they appear to be strong at.
     *
     * <p>Given only this institution's own figures about one person the caller is already
     * looking at: their qualification, their specialisation, what they teach, how those courses
     * did and what students said. No other person's data, and nothing from another institute.
     *
     * @param staffPublicId the identifier the API exposes
     * @return the reading, with the evidence it was made from
     * @throws com.smartcampus.campusIntellect.campus.exception.AiUnavailableException
     *         if the assistant is switched off or did not answer
     */
    StaffExpertiseResponse assessExpertise(String staffPublicId);

    /**
     * Writes the summary that opens a performance report.
     *
     * <p>The same figures the performance tab draws, read back as prose: the teaching they
     * carry, what the register says they held, what students answered and how their courses
     * did. Written on request rather than stored, because it is an account of figures that
     * change and a saved one would quietly go stale.
     *
     * <p>Given only this institution's own figures about one person the caller is already
     * looking at. No other person's data, nothing from another institute, and no name - the
     * reader knows whose record they opened.
     *
     * @param staffPublicId the identifier the API exposes
     * @return the summary, in labelled parts, with the evidence it was written from
     * @throws com.smartcampus.campusIntellect.campus.exception.AiUnavailableException
     *         if the assistant is switched off or did not answer
     */
    StaffPerformanceSummaryResponse summarisePerformance(String staffPublicId);
}
