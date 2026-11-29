package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;

/**
 * Who is calling, and which institute they are working in.
 *
 * <p>Both come from campus-core, which owns users and roles. This service stores neither, and
 * every row it writes is stamped with these two values rather than anything a request supplied.
 */
@Getter
public class CallerContext {

    /** campus-core BASE_USER.USER_ID of the caller. */
    private final Long userId;

    /** The institute, written to CUSTOMER_ID on every row. */
    private final Long instituteId;

    public CallerContext(Long userId, Long instituteId) {
        this.userId = userId;
        this.instituteId = instituteId;
    }
}
