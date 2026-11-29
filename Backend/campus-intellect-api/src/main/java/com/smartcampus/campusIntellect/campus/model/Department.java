package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * A department of the institution - the unit programmes, staff and students hang off.
 *
 * <p>Extends {@link Base}, so it carries the five columns every table in this schema carries:
 * {@code CUSTOMER_ID} (the institute, from BaseEntitySaas), {@code CREATOR},
 * {@code LAST_MODIFIER}, {@code CREATED_TIME} and {@code MODIFIED_TIME}. None of them is declared
 * here, which is the point of the base class.
 *
 * <p>The entity name is {@code CampusDepartment} rather than the class's own name. The older
 * {@code com.smartcampus.campusIntellect.model.Department} still maps this table for the previous
 * schema, and two entities sharing a name stop the persistence unit from building at all. The
 * explicit name lets the new implementation land before the old one is withdrawn.
 *
 * <p>{@code HOD_STAFF_ID} is a plain id rather than a mapped association. Pointing it at a Staff
 * entity would drag that whole aggregate into every department query, and the head's name comes
 * from campus-core anyway - this schema does not store it.
 */
@Entity(name = "CampusDepartment")
@Table(name = "DEPARTMENT")
@Getter
@Setter
@NamedQuery(
    name = "CampusDepartment.findByCodeForCustomer",
    query = "SELECT d FROM CampusDepartment d "
          + "WHERE d.code = :code AND d.customerId = :customerId AND d.deletedAt IS NULL")
@NamedQuery(
    name = "CampusDepartment.countActiveForCustomer",
    query = "SELECT COUNT(d) FROM CampusDepartment d "
          + "WHERE d.customerId = :customerId AND d.status = 'ACTIVE' AND d.deletedAt IS NULL")
public class Department extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    /**
     * Stable public identifier, safe to put in a URL or hand to another system.
     *
     * <p>Separate from {@link #id} so the database's own numbering is never exposed: a sequential
     * id tells an outsider how many departments exist and lets them guess the next one.
     */
    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    /** The institution within the tenant. A tenant may run more than one. */
    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    /** The faculty or school above this department, when there is one. */
    @Column(name = "PARENT_DEPARTMENT_ID")
    private Long parentDepartmentId;

    /** Short code, unique per institute - CSE, MECH. */
    @Column(name = "CODE", nullable = false, length = 20)
    private String code;

    @Column(name = "NAME", nullable = false, length = 150)
    private String name;

    @Column(name = "DESCRIPTION", columnDefinition = "text")
    private String description;

    /** STAFF.ID of the head of department. Null while the post is vacant. */
    @Column(name = "HOD_STAFF_ID")
    private Long hodStaffId;

    @Column(name = "EMAIL", length = 255)
    private String email;

    @Column(name = "PHONE", length = 20)
    private String phone;

    @Column(name = "ESTABLISHED_YEAR")
    private Integer establishedYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private DepartmentStatus status = DepartmentStatus.ACTIVE;

    /**
     * When the row was soft-deleted, or null while it is live.
     *
     * <p>A department is never removed: programmes, staff and students point at it, and those
     * references have to keep resolving. Every query filters on this being null.
     */
    @Column(name = "DELETED_AT")
    private LocalDateTime deletedAt;

    /**
     * Optimistic lock.
     *
     * <p>Two people editing the same department is ordinary - the registrar renames it while the
     * head sets an email - and without this the second write silently discards the first.
     */
    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
