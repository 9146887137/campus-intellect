package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.StudentTermEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Data access for {@link StudentTermEnrollment}.
 *
 * <p>Owned by {@code EnrolmentService}, which writes the first one. Later terms belong to the
 * progression service that will promote students between them.
 */
@Repository("campusStudentTermEnrollmentRepository")
public interface StudentTermEnrollmentRepository extends JpaRepository<StudentTermEnrollment, Long> {

    boolean existsByCustomerIdAndStudentIdAndTermId(Long customerId, Long studentId, Long termId);
}
