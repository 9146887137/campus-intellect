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
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Where one of the institution's people lives.
 *
 * <p>One table for staff and students both: an address has the same shape whoever is at it,
 * and two tables would mean two sets of the same validation and the same bugs.
 *
 * <p>{@code ownerId} is a plain id rather than a mapped association, because it points at
 * whichever table {@code ownerType} names and a foreign key cannot do that. Every service that
 * writes one has just read the owning row in the caller's own institute, so the id is never
 * something a request chose.
 */
@Entity(name = "CampusPersonAddress")
@Table(name = "PERSON_ADDRESS")
@Getter
@Setter
public class PersonAddress extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "OWNER_TYPE", nullable = false, length = 10)
    private AddressOwnerType ownerType;

    /** STAFF.ID or STUDENT.ID, according to {@link #ownerType}. */
    @Column(name = "OWNER_ID", nullable = false)
    private Long ownerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "ADDRESS_TYPE", nullable = false, length = 20)
    private AddressType addressType = AddressType.PERMANENT;

    @Column(name = "ADDRESS_LINE1", nullable = false, length = 200)
    private String addressLine1;

    @Column(name = "ADDRESS_LINE2", length = 200)
    private String addressLine2;

    @Column(name = "LANDMARK", length = 120)
    private String landmark;

    @Column(name = "CITY", nullable = false, length = 100)
    private String city;

    @Column(name = "DISTRICT", length = 100)
    private String district;

    @Column(name = "STATE", nullable = false, length = 100)
    private String state;

    @Column(name = "COUNTRY", nullable = false, length = 100)
    private String country = "India";

    @Column(name = "POSTCODE", length = 16)
    private String postcode;

    /** Where it is, when somebody has resolved it. Null everywhere nobody has. */
    @Column(name = "LATITUDE", precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(name = "LONGITUDE", precision = 10, scale = 7)
    private BigDecimal longitude;

    /** The one to show where only one can be. */
    @Column(name = "IS_PRIMARY", nullable = false)
    private Boolean primaryAddress = false;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
