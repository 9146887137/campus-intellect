package com.smartcampus.campusIntellect.campus.util;

import com.enttribe.core.generic.model.Base;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.exception.CampusAuthenticationException;

/**
 * Stamps the columns every campus row carries about who owns it and who touched it.
 *
 * <p>Three values decide whether a row can be trusted: the institute it belongs to, the person
 * who created it and the person who last changed it. All three come from the signed-in caller
 * resolved against campus-core, never from the request body, so a caller cannot write a row into
 * another institute or sign it with somebody else's name.
 *
 * <p>They are set here rather than in each service because the one that forgets is the one that
 * leaks: a row without {@code CUSTOMER_ID} is visible to no tenant filter and belongs to none,
 * and a row without {@code CREATOR} cannot be traced back to a person. Every campus service
 * calls {@link #stampNew} on insert and {@link #stampChange} on every write after that, so a new
 * module gets the same treatment as departments without its author having to know the rule.
 *
 * <p>A Hibernate entity listener would also work and was deliberately not used: the caller is
 * resolved over HTTP against core, and a flush is the wrong moment to make a network call that
 * can fail. The service already holds the resolved caller, so stamping there costs nothing.
 *
 * @see Base
 * @see CallerContext
 */
public final class CampusAudit {

    private static final String NO_CALLER =
            "The caller could not be resolved, so this row has no owner to be stamped with.";

    private CampusAudit() {
        // Static helpers only.
    }

    /**
     * Stamps a row that is about to be inserted.
     *
     * <p>Sets the tenant, the creator and the last modifier. The creator is written once and
     * never again - the column is {@code updatable = false} on the base class - so a later edit
     * cannot rewrite who made the row.
     *
     * @param row    the entity about to be saved for the first time
     * @param caller who is saving it
     * @param <T>    the entity type
     * @return the same row, stamped, so this can be used inline
     * @throws CampusAuthenticationException if the caller carries no user or institute
     */
    public static <T extends Base> T stampNew(T row, CallerContext caller) {
        requireCaller(caller);
        row.setCustomerId(caller.getInstituteId());
        row.setCreator(caller.getUserId());
        row.setLastModifier(caller.getUserId());
        return row;
    }

    /**
     * Stamps a row that is about to be changed, including a soft delete.
     *
     * <p>Leaves the tenant and the creator alone. A row does not change institute, and the
     * person who created it does not change either; only who touched it last.
     *
     * @param row    the entity being changed
     * @param caller who is changing it
     * @param <T>    the entity type
     * @return the same row, stamped, so this can be used inline
     * @throws CampusAuthenticationException if the caller carries no user
     */
    public static <T extends Base> T stampChange(T row, CallerContext caller) {
        requireCaller(caller);
        row.setLastModifier(caller.getUserId());
        return row;
    }

    /**
     * Refuses a caller that cannot own a row.
     *
     * <p>Both values come from core and both are needed. Writing a row with either missing would
     * produce a record nobody owns, which is worse than refusing the write.
     */
    private static void requireCaller(CallerContext caller) {
        if (caller == null || caller.getUserId() == null || caller.getInstituteId() == null) {
            throw new CampusAuthenticationException(NO_CALLER);
        }
    }
}
