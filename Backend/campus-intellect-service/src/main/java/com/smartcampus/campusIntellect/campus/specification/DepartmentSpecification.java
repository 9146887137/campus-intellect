package com.smartcampus.campusIntellect.campus.specification;

import com.smartcampus.campusIntellect.campus.model.Department;
import com.smartcampus.campusIntellect.campus.search.SearchableFields;
import org.springframework.data.jpa.domain.Specification;

import java.util.Map;

/**
 * What is true of every department this service returns, and what a caller may ask about.
 *
 * <p>Only what is NOT a filter lives here any more: the institute and the soft-delete marker,
 * which are applied to every query and are no caller's to choose. Everything a caller can ask
 * for is expressed as FIQL and turned into a predicate by {@code FiqlSpecifications}, against
 * the allow-list below.
 *
 * <p>That split is the point. One hand-written method per filter meant a new question needed a
 * new method, a new DTO field and a new line in the builder; now it needs a line in the
 * allow-list, and the two conditions that must never be optional stay in code where nobody can
 * pass them in.
 */
public final class DepartmentSpecification {

    /**
     * The fields a FIQL filter may name, mapped to entity properties.
     *
     * <p>Declared by hand. {@code customerId} is absent and must stay absent: the institute is
     * applied from the signed-in user, and a filter that could name it would be a way to read
     * another one's departments.
     *
     * <p>{@code deletedAt} is absent too - retired departments are excluded by the service, not
     * by anything a caller sends.
     */
    public static final SearchableFields SEARCHABLE = SearchableFields.of("Department", Map.ofEntries(
            Map.entry("publicId", "publicId"),
            Map.entry("code", "code"),
            Map.entry("name", "name"),
            Map.entry("description", "description"),
            Map.entry("email", "email"),
            Map.entry("phone", "phone"),
            Map.entry("status", "status"),
            Map.entry("establishedYear", "establishedYear"),
            Map.entry("parentDepartmentId", "parentDepartmentId"),
            Map.entry("hodStaffId", "hodStaffId"),
            Map.entry("institutionId", "institutionId"),
            Map.entry("createdTime", "createdTime"),
            Map.entry("modifiedTime", "modifiedTime")));

    private DepartmentSpecification() {
        // Specifications only; nothing to construct.
    }

    /** Rows of one institute. Always applied. */
    public static Specification<Department> belongsTo(Long customerId) {
        return (root, query, builder) -> builder.equal(root.get("customerId"), customerId);
    }

    /** Rows that have not been retired. Always applied. */
    public static Specification<Department> notDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("deletedAt"));
    }

}
