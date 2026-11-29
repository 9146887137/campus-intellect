package com.smartcampus.campusIntellect.campus.dto;

/**
 * Just enough of a department to name it on somebody else's row.
 *
 * <p>Staff, programmes and courses all show which department they belong to, and none of them
 * needs the whole department to do it. A record rather than a pair of loose strings, so the two
 * cannot be passed in the wrong order.
 *
 * @param publicId the identifier the API exposes
 * @param name     what to print
 */
public record DepartmentRef(String publicId, String name) {
}
