package com.smartcampus.campusIntellect.campus.integration;

import com.smartcampus.campusIntellect.campus.dto.CorePerson;

import java.util.Collection;
import java.util.Map;

/**
 * Names for the user ids this service stores.
 *
 * <p>Campus rows record who created and last changed them as campus-core {@code BASE_USER}
 * ids - core owns people, this service does not copy them. A screen showing "last changed by
 * 41" is useless, so the ids are turned into names here, at the edge, rather than by denormalising
 * a name into every table where it would immediately start going stale.
 *
 * <p>Only ids this service already holds should be passed in. A name is not sensitive, but asking
 * core about an id the caller's own rows never mentioned would be a lookup the caller has no
 * business making.
 */
public interface CoreUserDirectoryService {

    /**
     * Display names for a set of users.
     *
     * <p>Decoration, not data: an id core cannot answer for is simply absent from the result, and
     * core being unreachable gives an empty map rather than failing the request that wanted it.
     *
     * @param userIds core user ids; null and duplicate entries are ignored
     * @return name by user id, holding an entry only for the ids that resolved
     */
    Map<Long, String> namesByIdFor(Collection<Long> userIds);

    /**
     * One person in full, for a profile rather than a column.
     *
     * <p>More than {@link #namesByIdFor} returns and read fresh each time: a profile is opened
     * deliberately and should show what core holds now, not what it held when a list was drawn.
     *
     * @param userId the campus-core user id, which must be one this service's own rows carry
     * @return the person, or null when core could not be asked or knows no such user
     */
    CorePerson personFor(Long userId);
}
