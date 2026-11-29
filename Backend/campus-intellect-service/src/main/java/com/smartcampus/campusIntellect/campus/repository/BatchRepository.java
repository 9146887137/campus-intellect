package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.Batch;
import com.smartcampus.campusIntellect.campus.model.BatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data access for {@link Batch}.
 *
 * <p>Owned by {@code BatchService}. The admissions and student services ask that one for a
 * batch rather than reading the table, which is what keeps "which batch may this student join"
 * a question with a single answer.
 */
@Repository("campusBatchRepository")
public interface BatchRepository extends JpaRepository<Batch, Long> {

    Optional<Batch> findByPublicIdAndCustomerId(String publicId, Long customerId);

    /** Every batch of this institute, newest intake first. */
    List<Batch> findByCustomerIdOrderByIdDesc(Long customerId);

    List<Batch> findByCustomerIdAndProgramIdOrderByIdDesc(Long customerId, Long programId);

    List<Batch> findByCustomerIdAndStatusOrderByIdDesc(Long customerId, BatchStatus status);

    List<Batch> findByCustomerIdAndProgramIdAndStatusOrderByIdDesc(
            Long customerId, Long programId, BatchStatus status);

    /**
     * Whether an institution already uses a batch code.
     *
     * <p>By institution, as the database's own key is: two institutions of a group both
     * calling their 2026 intake "B26" is normal.
     */
    boolean existsByCodeAndInstitutionId(String code, Long institutionId);
}
