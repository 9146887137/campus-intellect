package com.smartcampus.campusIntellect.campus.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * What every generic search takes: a filter, a window, and an order.
 *
 * <p>One request shape for every list, so a caller that can search departments can search staff
 * without learning a second set of parameters. What differs between lists is which fields the
 * filter may name, and each list says so when asked for one it does not have.
 *
 * <p>The institute is not here, and no filter may name it. It comes from the signed-in user and
 * is applied to every search, count and read - so a caller cannot widen a search beyond their
 * own institute by editing a parameter.
 */
@Getter
@Setter
public class FiqlSearchRequest {

    /**
     * The filter, in FIQL.
     *
     * <p>Examples: {@code status==ACTIVE}, {@code name==*science*;status==ACTIVE},
     * {@code establishedYear=ge=1990,code=in=(CSE,ECE)}. Blank means no restriction beyond the
     * institute.
     *
     * <p>Capped in length because it ends up in a query: a filter longer than this is not a
     * search, it is an attempt to find the parser's limits.
     */
    @Size(max = 2000, message = "filter must be at most 2000 characters")
    private String filter;

    /** How many rows to skip. */
    @Min(value = 0, message = "offset must be 0 or greater")
    private Integer offset = 0;

    /** How many rows to return. Capped at 200, as every list here is. */
    @Min(value = 1, message = "limit must be at least 1")
    @Max(value = 200, message = "limit must be at most 200")
    private Integer limit = 25;

    /** A field to order by, from the same list the filter may name. */
    @Size(max = 60, message = "orderBy must be at most 60 characters")
    private String orderBy;

    /** ASC or DESC, case-insensitive. */
    private String orderDirection = "ASC";
}
