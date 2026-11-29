package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.AddressOwnerType;
import com.smartcampus.campusIntellect.campus.model.PersonAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data access for {@link PersonAddress}.
 *
 * <p>Owned by {@code PersonAddressService}. Both the staff and the student services ask that
 * one rather than this, so the rule that an address is always read and written inside the
 * caller's own institute lives in a single place.
 */
@Repository("campusPersonAddressRepository")
public interface PersonAddressRepository extends JpaRepository<PersonAddress, Long> {

    /**
     * Every address of one person.
     *
     * @param customerId the institute, from the caller's token
     * @param ownerType  STAFF or STUDENT
     * @param ownerId    that record's id
     * @return their addresses, in no particular order
     */
    List<PersonAddress> findByCustomerIdAndOwnerTypeAndOwnerId(
            Long customerId, AddressOwnerType ownerType, Long ownerId);

    /**
     * Removes every address of one person.
     *
     * <p>Used before writing a replacement set: the list is sent whole, so what is gone is
     * what is absent, and that cannot be worked out one row at a time.
     *
     * @param customerId the institute, from the caller's token
     * @param ownerType  STAFF or STUDENT
     * @param ownerId    that record's id
     */
    void deleteByCustomerIdAndOwnerTypeAndOwnerId(
            Long customerId, AddressOwnerType ownerType, Long ownerId);
}
