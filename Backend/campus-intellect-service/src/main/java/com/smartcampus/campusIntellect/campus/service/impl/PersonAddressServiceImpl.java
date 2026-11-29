package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AddressRequest;
import com.smartcampus.campusIntellect.campus.dto.AddressResponse;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.mapper.AddressMapper;
import com.smartcampus.campusIntellect.campus.model.AddressOwnerType;
import com.smartcampus.campusIntellect.campus.model.AddressType;
import com.smartcampus.campusIntellect.campus.model.PersonAddress;
import com.smartcampus.campusIntellect.campus.repository.PersonAddressRepository;
import com.smartcampus.campusIntellect.campus.service.PersonAddressService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Implementation of {@link PersonAddressService}.
 *
 * <p>Replaces rather than merges. An address list arrives whole because that is the only way a
 * caller can say an address is gone, and a service that tried to work out which rows to keep
 * from a partial list would be guessing at the one thing the caller actually knows.
 *
 * <p>Takes the caller and the owning record from the service above it rather than resolving
 * them again. That service has already established that this institute has this person; asking
 * core a second time would be a second answer to a settled question.
 */
@Service("campusPersonAddressService")
public class PersonAddressServiceImpl implements PersonAddressService {

    private static final Logger logger = LogManager.getLogger(PersonAddressServiceImpl.class);

    private static final String READ_FAILED = "The addresses could not be read.";
    private static final String SAVE_FAILED = "The addresses could not be saved.";
    private static final String DUPLICATE_KIND =
            "A person may have one address of each kind. %s was sent twice.";

    private final PersonAddressRepository repository;
    private final AddressMapper mapper;

    public PersonAddressServiceImpl(PersonAddressRepository repository, AddressMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> addressesFor(AddressOwnerType ownerType, Long ownerId,
                                              CallerContext caller) {
        logger.debug("Inside PersonAddressServiceImpl method addressesFor {} {}", ownerType, ownerId);
        try {
            return mapper.toResponses(repository.findByCustomerIdAndOwnerTypeAndOwnerId(
                    caller.getInstituteId(), ownerType, ownerId));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the addresses of {} {}", ownerType, ownerId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public List<AddressResponse> replaceAddresses(AddressOwnerType ownerType, Long ownerId,
                                                  Long institutionId, List<AddressRequest> requests,
                                                  CallerContext caller) {
        logger.info("Inside PersonAddressServiceImpl method replaceAddresses for {} {}",
                ownerType, ownerId);

        if (requests == null) {
            // Not the same as an empty list: a caller that sent no addresses at all is editing
            // something else, and should not have what is on file deleted as a side effect.
            return addressesFor(ownerType, ownerId, caller);
        }

        try {
            rejectRepeatedKinds(requests);

            Map<AddressType, PersonAddress> before = currentByKind(ownerType, ownerId, caller);

            repository.deleteByCustomerIdAndOwnerTypeAndOwnerId(
                    caller.getInstituteId(), ownerType, ownerId);
            repository.flush();

            List<PersonAddress> rows =
                    newAddresses(requests, ownerType, ownerId, institutionId, caller);
            keepResolvedCoordinates(rows, before);

            List<PersonAddress> saved = repository.saveAll(rows);

            logger.info("Stored {} address(es) for {} {}", saved.size(), ownerType, ownerId);

            return mapper.toResponses(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to save the addresses of {} {}", ownerType, ownerId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    /** What is on file now, by kind, so an edit can be compared with it. */
    private Map<AddressType, PersonAddress> currentByKind(AddressOwnerType ownerType, Long ownerId,
                                                          CallerContext caller) {
        Map<AddressType, PersonAddress> byKind = new EnumMap<>(AddressType.class);

        for (PersonAddress address : repository.findByCustomerIdAndOwnerTypeAndOwnerId(
                caller.getInstituteId(), ownerType, ownerId)) {
            byKind.put(address.getAddressType(), address);
        }
        return byKind;
    }

    /**
     * Carries resolved coordinates across an edit that did not mention them.
     *
     * <p>Coordinates come from a geocoder, not from an administrator typing them, so a form
     * with no fields for them must not wipe them: somebody correcting a postcode would
     * silently take the address off the map.
     *
     * <p>Only when the street and city still match. An address that has been changed to a
     * different place is a different place, and keeping the old pin would put it there.
     */
    private void keepResolvedCoordinates(List<PersonAddress> rows,
                                         Map<AddressType, PersonAddress> before) {
        for (PersonAddress row : rows) {
            if (row.getLatitude() != null && row.getLongitude() != null) {
                continue;
            }

            PersonAddress previous = before.get(row.getAddressType());
            if (previous != null && samePlace(previous, row)) {
                row.setLatitude(previous.getLatitude());
                row.setLongitude(previous.getLongitude());
            }
        }
    }

    private boolean samePlace(PersonAddress previous, PersonAddress row) {
        return equalsIgnoringCase(previous.getAddressLine1(), row.getAddressLine1())
                && equalsIgnoringCase(previous.getCity(), row.getCity());
    }

    private boolean equalsIgnoringCase(String left, String right) {
        return left != null && right != null && left.trim().equalsIgnoreCase(right.trim());
    }

    /** The rows to write, each stamped and owned. */
    private List<PersonAddress> newAddresses(List<AddressRequest> requests,
                                             AddressOwnerType ownerType, Long ownerId,
                                             Long institutionId, CallerContext caller) {
        List<PersonAddress> rows = new ArrayList<>(requests.size());

        for (AddressRequest request : requests) {
            PersonAddress address = mapper.toNewEntity(request);
            address.setPublicId(newPublicId());
            address.setOwnerType(ownerType);
            address.setOwnerId(ownerId);
            address.setInstitutionId(institutionId);
            rows.add(CampusAudit.stampNew(address, caller));
        }

        ensureOnePrimary(rows);
        return rows;
    }

    /**
     * Refuses two addresses of the same kind.
     *
     * <p>The database would refuse them too, as a unique-key violation surfacing as a 500.
     * Checked here so the caller is told which kind was repeated.
     */
    private void rejectRepeatedKinds(List<AddressRequest> requests) {
        Set<AddressType> seen = EnumSet.noneOf(AddressType.class);

        for (AddressRequest request : requests) {
            if (!seen.add(request.getAddressType())) {
                throw new InvalidReferenceException("addressType",
                        String.format(DUPLICATE_KIND, request.getAddressType()));
            }
        }
    }

    /**
     * Makes sure exactly one address is the primary one.
     *
     * <p>A screen shows one address where it has room for one, so there has to be an answer to
     * which. If nobody said, the first is it; if several did, the first of those is.
     */
    private void ensureOnePrimary(List<PersonAddress> rows) {
        if (rows.isEmpty()) {
            return;
        }

        boolean found = false;
        for (PersonAddress address : rows) {
            if (Boolean.TRUE.equals(address.getPrimaryAddress()) && !found) {
                found = true;
            } else {
                address.setPrimaryAddress(false);
            }
        }

        if (!found) {
            rows.get(0).setPrimaryAddress(true);
        }
    }

    private String newPublicId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }
}
