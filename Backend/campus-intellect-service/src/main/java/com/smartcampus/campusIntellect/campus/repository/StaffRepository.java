package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Data access for {@link Staff}.
 *
 * <p>Owned by {@code StaffService}; no other service injects it. A service that needs staff
 * figures asks that one.
 */
@Repository("campusStaffRepository")
public interface StaffRepository extends JpaRepository<Staff, Long>, JpaSpecificationExecutor<Staff> {

    /**
     * One member of staff of this institute, by public identifier.
     *
     * @param publicId   the identifier the API exposes
     * @param customerId the institute, from the caller's token
     * @return the member of staff, if this institute has one with that id
     */
    Optional<Staff> findByPublicIdAndCustomerId(String publicId, Long customerId);

    /**
     * Whether this institute already employs somebody under a code.
     *
     * <p>Checked before an appointment is written, so a duplicate is a 409 naming the field
     * rather than a constraint violation surfacing as a 500.
     *
     * @param employeeCode the code being claimed
     * @param customerId   the institute, from the caller's token
     * @return true when the code is taken
     */
    boolean existsByEmployeeCodeAndCustomerId(String employeeCode, Long customerId);

    /**
     * The same, ignoring one row.
     *
     * <p>For an edit: a record keeping its own code must not collide with itself.
     *
     * @param employeeCode the code being claimed
     * @param customerId   the institute, from the caller's token
     * @param id           the row being edited
     * @return true when another member of staff of this institute holds the code
     */
    boolean existsByEmployeeCodeAndCustomerIdAndIdNot(String employeeCode, Long customerId, Long id);
}
