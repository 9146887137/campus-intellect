package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * An institution of the tenant - the college or school departments, programmes and students
 * belong to.
 *
 * <p>Read-only here. The rows are issued by the identity registry and synced in, which is why
 * {@code ID} carries no {@code @GeneratedValue}: this service never numbers one. Nothing in this
 * package writes the table, and the few columns below are the ones a caller needs in order to
 * choose an institution - the registry owns the rest.
 *
 * <p>Extends {@link Base} like every other entity in this schema, so {@code CUSTOMER_ID} and the
 * four audit columns come from one place. {@code CUSTOMER_ID} is what scopes a lookup to the
 * caller's tenant.
 */
@Entity(name = "CampusInstitution")
@Table(name = "INSTITUTION")
@Getter
@Setter
public class Institution extends Base {

    private static final long serialVersionUID = 1L;

    /**
     * Issued by the identity registry, never generated here.
     *
     * <p>This is the value a department's {@code INSTITUTION_ID} points at.
     */
    @Id
    @Column(name = "ID", updatable = false)
    private Long id;

    /** Stable public identifier, safe to put in a URL. */
    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    /** Short code used in roll numbers and receipts. */
    @Column(name = "CODE", nullable = false, length = 20)
    private String code;

    @Column(name = "NAME", nullable = false, length = 200)
    private String name;

    /** What it is called in a narrow column, when that differs from the full name. */
    @Column(name = "SHORT_NAME", length = 60)
    private String shortName;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private InstitutionStatus status = InstitutionStatus.ACTIVE;
}
