package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.OfferingFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Data access for {@link OfferingFeedback}.
 *
 * <p>Owned by {@code StaffPerformanceService}. Reading feedback in bulk goes through
 * {@code StaffPerformanceDao} instead: a teacher's page needs averages and counts, and loading
 * every row to add them up in Java would be the wrong shape as soon as a course has a hundred
 * students.
 */
@Repository("campusOfferingFeedbackRepository")
public interface OfferingFeedbackRepository extends JpaRepository<OfferingFeedback, Long> {

    /**
     * Whether this student has already rated this teaching.
     *
     * <p>Checked before the insert so a second attempt is a 409 that says so, rather than a
     * unique-key violation surfacing as a 500.
     *
     * @param customerId the institute, from the caller's token
     * @param offeringId the offering being rated
     * @param staffId    the person being rated
     * @param studentId  the student rating them
     * @return true when they have already given feedback
     */
    boolean existsByCustomerIdAndOfferingIdAndStaffIdAndStudentId(
            Long customerId, Long offeringId, Long staffId, Long studentId);
}
