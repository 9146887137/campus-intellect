package com.smartcampus.campusIntellect.campus.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

/**
 * The paging and sorting every list endpoint accepts.
 *
 * <p>Inherited rather than repeated: four lists each declaring their own page, size, sortBy and
 * sortDirection is four places to change the cap, and four chances for one of them to be missed.
 */
@Getter
@Setter
public class PageableSearchRequest {

    @Min(value = 0, message = "page must be 0 or greater")
    private Integer page = 0;

    /**
     * Rows per page.
     *
     * <p>Capped at 200. An uncapped size lets one request pull a whole table into memory, and
     * nothing in the interface asks for more than a screenful at a time.
     */
    @Min(value = 1, message = "size must be at least 1")
    @Max(value = 200, message = "size must be at most 200")
    private Integer size = 25;

    /** Property to order by. Validated against an allow-list in each specification. */
    private String sortBy;

    /** ASC or DESC, case-insensitive. */
    private String sortDirection = "ASC";
}
