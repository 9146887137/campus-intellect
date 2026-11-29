package com.smartcampus.campusIntellect.campus.specification;

import com.smartcampus.campusIntellect.campus.model.Staff;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import com.smartcampus.campusIntellect.campus.search.SearchableFields;
import org.springframework.data.jpa.domain.Specification;

import java.util.Map;

/**
 * What is true of every member of staff this service returns, and what a caller may ask about.
 *
 * <p>Same split as {@code DepartmentSpecification}: the conditions nobody may choose are
 * written here as methods, and everything a caller can ask for goes through the FIQL allow-list
 * below. A new question is a line in the map rather than a new method, a new DTO field and a
 * new branch in a builder.
 */
public final class StaffSpecification {

    /**
     * The fields a FIQL filter may name, mapped to entity properties.
     *
     * <p>{@code customerId} is absent and must stay absent - the institute comes from the
     * signed-in user, and a filter that could name it would be a way to read another
     * institute's staff.
     *
     * <p>{@code departmentId} is absent too, though the column exists. A caller addresses
     * departments by public id everywhere else, and letting a filter name the numeric id would
     * both leak it and invite guessing; the department is narrowed with the
     * {@code departmentPublicId} parameter instead, which the service resolves and checks.
     *
     * <p>{@code userId} is absent for the same reason: it is campus-core's key, not a field for
     * this institute's staff list to be sliced by.
     */
    public static final SearchableFields SEARCHABLE = SearchableFields.of("Staff", Map.ofEntries(
            Map.entry("publicId", "publicId"),
            Map.entry("employeeCode", "employeeCode"),
            Map.entry("designation", "designation"),
            Map.entry("staffCategory", "staffCategory"),
            Map.entry("employmentType", "employmentType"),
            Map.entry("status", "status"),
            Map.entry("joiningDate", "joiningDate"),
            Map.entry("confirmationDate", "confirmationDate"),
            Map.entry("relievingDate", "relievingDate"),
            Map.entry("highestQualification", "highestQualification"),
            Map.entry("specialization", "specialization"),
            Map.entry("teachingLoadHoursPerWeek", "teachingLoadHoursPerWeek"),
            Map.entry("priorExperienceMonths", "priorExperienceMonths"),
            Map.entry("officialEmail", "officialEmail"),
            Map.entry("officialPhone", "officialPhone"),
            Map.entry("createdTime", "createdTime"),
            Map.entry("modifiedTime", "modifiedTime")));

    private StaffSpecification() {
        // Specifications only; nothing to construct.
    }

    /** Rows of one institute. Always applied. */
    public static Specification<Staff> belongsTo(Long customerId) {
        return (root, query, builder) -> builder.equal(root.get("customerId"), customerId);
    }

    /**
     * Rows of one department.
     *
     * <p>Null means no narrowing, so this can be combined unconditionally by a caller that may
     * or may not have been given a department.
     */
    public static Specification<Staff> inDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("departmentId"), departmentId);
    }

    public static Specification<Staff> hasCategory(StaffCategory category) {
        if (category == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("staffCategory"), category);
    }

    public static Specification<Staff> hasStatus(StaffStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }
}
