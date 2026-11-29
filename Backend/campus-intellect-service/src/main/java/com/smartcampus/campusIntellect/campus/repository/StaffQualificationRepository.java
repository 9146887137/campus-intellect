package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.StaffQualification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data access for {@link StaffQualification}.
 *
 * <p>Owned by {@code StaffService}. Reading for a profile goes through here rather than
 * through {@code StaffProfileDao}: a person's qualifications are their own rows, with no join
 * to anything, so there is nothing a native query would buy.
 */
@Repository("campusStaffQualificationRepository")
public interface StaffQualificationRepository extends JpaRepository<StaffQualification, Long> {

    /**
     * Every qualification one member of staff holds, most recent first.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return their qualifications
     */
    List<StaffQualification> findByCustomerIdAndStaffIdOrderByCompletionYearDescIdDesc(
            Long customerId, Long staffId);

    /**
     * Removes every qualification of one member of staff.
     *
     * <p>Used before writing a replacement set, for the same reason addresses are replaced
     * whole: a list sent in full is the only way to say which rows are gone.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     */
    void deleteByCustomerIdAndStaffId(Long customerId, Long staffId);
}
