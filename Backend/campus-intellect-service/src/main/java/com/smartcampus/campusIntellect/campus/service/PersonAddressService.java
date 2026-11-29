package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.AddressRequest;
import com.smartcampus.campusIntellect.campus.dto.AddressResponse;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.model.AddressOwnerType;

import java.util.List;

/**
 * Where the institution's people live.
 *
 * <p>One service for staff and students both, because an address behaves the same whoever is
 * at it. The owning service - staff or student - resolves the person and the institute and
 * passes them in; this one never resolves a caller of its own, so an address can only ever be
 * written against a record somebody has already been allowed to read.
 */
public interface PersonAddressService {

    /**
     * Every address one person has.
     *
     * @param ownerType STAFF or STUDENT
     * @param ownerId   that record's id, already checked against the caller's institute
     * @param caller    who is asking
     * @return their addresses, primary first; empty when none is recorded
     */
    List<AddressResponse> addressesFor(AddressOwnerType ownerType, Long ownerId, CallerContext caller);

    /**
     * Replaces everything on file for one person.
     *
     * <p>The list is sent whole and stored whole: an address that is absent has been removed,
     * which is a question a partial update cannot answer. Sending an empty list clears them.
     *
     * @param ownerType      STAFF or STUDENT
     * @param ownerId        that record's id, already checked against the caller's institute
     * @param institutionId  the institution the owning record belongs to
     * @param requests       the addresses to keep; null is read as "no change", empty as "none"
     * @param caller         who is writing
     * @return the addresses as stored
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if two of them claim the same kind
     */
    List<AddressResponse> replaceAddresses(AddressOwnerType ownerType, Long ownerId,
                                           Long institutionId, List<AddressRequest> requests,
                                           CallerContext caller);
}
