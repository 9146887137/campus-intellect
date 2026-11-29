package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.Institution;
import com.smartcampus.campusIntellect.campus.model.InstitutionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data access for {@link Institution}.
 *
 * <p>Owned by {@code InstitutionService}; no other service injects it. A service that needs to
 * check an institution asks that one.
 *
 * <p>No {@code JpaSpecificationExecutor}: there is nothing to filter dynamically. A tenant's
 * institutions are few and are always wanted in full.
 */
@Repository("campusInstitutionRepository")
public interface InstitutionRepository extends JpaRepository<Institution, Long> {

    /**
     * The tenant's institutions with a given status, by name.
     *
     * @param customerId the tenant, from the caller's token
     * @param status     which institutions to return
     * @return the matching institutions, ordered by name
     */
    List<Institution> findByCustomerIdAndStatusOrderByNameAsc(Long customerId, InstitutionStatus status);
}
