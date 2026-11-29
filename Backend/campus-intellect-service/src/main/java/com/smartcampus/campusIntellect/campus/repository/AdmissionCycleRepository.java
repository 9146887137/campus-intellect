package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.AdmissionCycle;
import com.smartcampus.campusIntellect.campus.model.AdmissionCycleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data access for {@link AdmissionCycle}.
 *
 * <p>Owned by {@code AdmissionCycleService}; no other service injects it.
 */
@Repository("campusAdmissionCycleRepository")
public interface AdmissionCycleRepository extends JpaRepository<AdmissionCycle, Long> {

    Optional<AdmissionCycle> findByPublicIdAndCustomerId(String publicId, Long customerId);

    List<AdmissionCycle> findByCustomerIdOrderByOpensOnDesc(Long customerId);

    List<AdmissionCycle> findByCustomerIdAndStatusOrderByOpensOnDesc(
            Long customerId, AdmissionCycleStatus status);

    boolean existsByCodeAndCustomerId(String code, Long customerId);
}
