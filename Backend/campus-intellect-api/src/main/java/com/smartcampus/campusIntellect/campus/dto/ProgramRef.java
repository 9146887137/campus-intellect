package com.smartcampus.campusIntellect.campus.dto;

/**
 * Just enough of a programme to name it on a student's row.
 *
 * <p>The counterpart of {@link DepartmentRef}, and there for the same reason: a list of students
 * shows which programme each is on, and needs nothing else about it.
 *
 * @param publicId the identifier the API exposes
 * @param name     what to print
 *
 * <p>The department comes with it because almost everything that names a programme also names
 * its department - a student row, a course list - and fetching it separately would be a second
 * query for a column already in hand.
 */
public record ProgramRef(String publicId, String name,
                         String departmentPublicId, String departmentName) {
}
