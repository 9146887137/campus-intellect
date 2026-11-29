package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A post one member of staff holds in one department, between two dates.
 *
 * <p>The appointment itself, not a flag on the department: who runs a department changes, and a
 * product that only stores the current answer cannot say who signed something last year. The row
 * with no {@code validTill} is the current holder; the rest are the history and are never
 * rewritten.
 *
 * <p>{@code ACTIVE_GUARD} is deliberately not mapped. The database generates it from
 * {@code validTill} so a unique key can hold "one live row per person, department and post"; a
 * service that wrote it could put a second live row in by setting it to something else.
 */
@Entity(name = "CampusStaffDepartmentRole")
@Table(name = "STAFF_DEPARTMENT_ROLE")
@Getter
@Setter
public class StaffDepartmentRole extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "STAFF_ID", nullable = false)
    private Long staffId;

    @Column(name = "DEPARTMENT_ID", nullable = false)
    private Long departmentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "ROLE_IN_DEPARTMENT", nullable = false, length = 20)
    private DepartmentRole roleInDepartment;

    /** The day the appointment takes effect. */
    @Column(name = "VALID_FROM", nullable = false)
    private LocalDate validFrom;

    /** The last day it applied, or null while it still does. */
    @Column(name = "VALID_TILL")
    private LocalDate validTill;
}
