package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.AdmissionApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Data access for {@link AdmissionApplication}.
 *
 * <p>Owned by {@code AdmissionApplicationService}; the offer and enrolment services reach
 * applications through it, not around it.
 */
@Repository("campusAdmissionApplicationRepository")
public interface AdmissionApplicationRepository
        extends JpaRepository<AdmissionApplication, Long>, JpaSpecificationExecutor<AdmissionApplication> {

    Optional<AdmissionApplication> findByPublicIdAndCustomerId(String publicId, Long customerId);

    /**
     * How many applications an institution has filed under a cycle.
     *
     * <p>Used to number the next one, so the number says which intake it belongs to.
     */
    long countByCustomerIdAndCycleId(Long customerId, Long cycleId);

    boolean existsByApplicationNumberAndInstitutionId(String applicationNumber, Long institutionId);

    /**
     * The application a student came from.
     *
     * <p>One application becomes at most one student, so the link reads both ways: a student's
     * file can show the certificates produced at admission without a second copy of them.
     */
    Optional<AdmissionApplication> findByCustomerIdAndEnrolledStudentId(
            Long customerId, Long enrolledStudentId);
}
