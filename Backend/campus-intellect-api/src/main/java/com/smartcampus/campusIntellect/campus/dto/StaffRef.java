package com.smartcampus.campusIntellect.campus.dto;

/**
 * Just enough of a member of staff to name them on somebody else's row.
 *
 * <p>A department's head, a course's teacher, an application's owner: each needs a name and a
 * way to link to the person, and none of them needs the employment record behind it. A record
 * rather than four loose strings, so they cannot be passed in the wrong order.
 *
 * @param publicId     the identifier the API exposes
 * @param employeeCode what the institution calls them
 * @param fullName     their name from campus-core, or null where core could not be asked
 * @param designation  their post, which is what distinguishes two people with one name
 */
public record StaffRef(String publicId, String employeeCode, String fullName, String designation) {
}
