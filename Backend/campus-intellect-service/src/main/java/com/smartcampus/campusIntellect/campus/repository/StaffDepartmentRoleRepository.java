package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.DepartmentRole;
import com.smartcampus.campusIntellect.campus.model.StaffDepartmentRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data access for {@link StaffDepartmentRole}.
 *
 * <p>Owned by {@code DepartmentHeadService}; no other service injects it. A service that needs
 * to know who holds a post asks that one.
 */
@Repository("campusStaffDepartmentRoleRepository")
public interface StaffDepartmentRoleRepository extends JpaRepository<StaffDepartmentRole, Long> {

    /**
     * The live appointments to one post in one department.
     *
     * <p>A list rather than an optional on purpose: the database allows one live row per person
     * and post, not one per department, so two heads are possible in the data even though they
     * are not possible in an institution. The service closes whatever it finds rather than
     * assuming there is at most one and quietly leaving a second behind.
     *
     * @param customerId   the institute, from the caller's token
     * @param departmentId the department
     * @param role         the post
     * @return the live rows, newest appointment first
     */
    List<StaffDepartmentRole> findByCustomerIdAndDepartmentIdAndRoleInDepartmentAndValidTillIsNullOrderByValidFromDesc(
            Long customerId, Long departmentId, DepartmentRole role);

    /**
     * Every appointment to one post in one department, current first.
     *
     * @param customerId   the institute
     * @param departmentId the department
     * @param role         the post
     * @return the appointments, the live one first and then by date
     */
    List<StaffDepartmentRole> findByCustomerIdAndDepartmentIdAndRoleInDepartmentOrderByValidFromDesc(
            Long customerId, Long departmentId, DepartmentRole role);
}
