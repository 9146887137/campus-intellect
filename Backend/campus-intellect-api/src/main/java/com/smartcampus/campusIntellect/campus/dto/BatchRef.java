package com.smartcampus.campusIntellect.campus.dto;

/**
 * Just enough of a batch to name it on somebody else's row.
 *
 * <p>An offer says which group the place is in; a student list says which group they are in.
 * Neither needs the batch's capacity or its dates.
 *
 * @param publicId the identifier the API exposes
 * @param code     what a class list calls it
 * @param name     what to print
 */
public record BatchRef(String publicId, String code, String name) {
}
