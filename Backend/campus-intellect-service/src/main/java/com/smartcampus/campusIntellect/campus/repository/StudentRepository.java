package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data access for {@link Student}.
 *
 * <p>Owned by {@code StudentService}; no other service injects it.
 */
@Repository("campusStudentRepository")
public interface StudentRepository
        extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {

    /** One student of this institute, by public identifier. */
    Optional<Student> findByPublicIdAndCustomerId(String publicId, Long customerId);

    /**
     * Whether an institution already has a student under an admission number.
     *
     * <p>Checked before an enrolment is written, so a clash is caught while a number can still
     * be chosen rather than surfacing as a constraint violation.
     *
     * @param admissionNumber the number being claimed
     * @param institutionId   the institution, which is what the number is unique within
     * @return true when the number is taken
     */
    boolean existsByAdmissionNumberAndInstitutionId(String admissionNumber, Long institutionId);

    /**
     * The student holding one of the numbers that identify a person.
     *
     * <p>By institution rather than by institute, because that is what the unique keys are:
     * two institutions of the same group may each have the same person as a student, and one
     * of them seeing the other's record would be a leak rather than a duplicate check.
     *
     * @param institutionId the institution
     * @param aadhaarNumber the national identity number, already normalised
     * @return the student holding it, if any
     */
    Optional<Student> findByInstitutionIdAndAadhaarNumber(Long institutionId, String aadhaarNumber);

    Optional<Student> findByInstitutionIdAndPanNumber(Long institutionId, String panNumber);

    Optional<Student> findByInstitutionIdAndPersonalEmail(Long institutionId, String personalEmail);

    Optional<Student> findByInstitutionIdAndPersonalPhone(Long institutionId, String personalPhone);

    /**
     * How many students this institute has, for numbering the next one.
     *
     * @param customerId the institute, from the caller's token
     * @return the count
     */
    long countByCustomerId(Long customerId);

    /** How many students a batch holds, for the next roll number in it. */
    long countByCustomerIdAndBatchId(Long customerId, Long batchId);

    /** Whether a roll number is taken, which is per institution like the rest. */
    boolean existsByRollNumberAndInstitutionId(String rollNumber, Long institutionId);

    /**
     * The roll numbers already given out in one batch.
     *
     * <p>Read rather than counted, because the next number has to follow the highest one
     * given rather than the number of students: a batch somebody has left would otherwise
     * reissue a number that is printed on a mark sheet.
     *
     * @param customerId the institute, from the caller's token
     * @param batchId    the batch
     * @return the roll numbers, which may be empty
     */
    @Query("SELECT s.rollNumber FROM CampusStudent s "
            + "WHERE s.customerId = :customerId AND s.batchId = :batchId "
            + "AND s.rollNumber IS NOT NULL")
    List<String> rollNumbersIn(@Param("customerId") Long customerId, @Param("batchId") Long batchId);
}
