package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse;

/**
 * What the institution has recorded about one student's studies.
 *
 * <p>Everything here is derived when it is asked for - attendance from the register, performance
 * from the published results, credits from the results that carried them - so no figure on a
 * student's page can drift from the records behind it.
 */
public interface StudentRecordService {

    /**
     * One student's academic record, in full.
     *
     * @param studentPublicId the identifier the API exposes
     * @return the totals, their terms, their courses, their marks, their assignments and the
     *         tasks assigned to them; each part empty where nothing has been recorded
     * @throws com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException
     *         if this institute has no student with that id
     */
    StudentRecordResponse forStudent(String studentPublicId);
}
