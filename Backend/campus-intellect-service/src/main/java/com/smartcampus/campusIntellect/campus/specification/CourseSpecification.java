package com.smartcampus.campusIntellect.campus.specification;

import com.smartcampus.campusIntellect.campus.dto.CourseSearchRequest;
import com.smartcampus.campusIntellect.campus.model.Course;
import com.smartcampus.campusIntellect.campus.model.CourseStatus;
import com.smartcampus.campusIntellect.campus.model.CourseType;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The filters the course list can be narrowed by.
 *
 * <p>The institute and the soft-delete marker are always applied, for the reason given on
 * {@link ProgramSpecification}.
 */
public final class CourseSpecification {

    /** Properties a caller may sort by. Anything else falls back to code. */
    public static final Set<String> SORTABLE = Set.of(
            "code", "title", "credits", "status", "createdTime", "modifiedTime");

    private CourseSpecification() {
        // Specifications only; nothing to construct.
    }

    /**
     * Builds the whole query from a search request.
     *
     * @param request      the filters, any of which may be null
     * @param customerId   the institute, from the caller's token
     * @param departmentId the department the request named, already resolved; null for none
     * @return the specification to run
     */
    public static Specification<Course> from(CourseSearchRequest request, Long customerId, Long departmentId) {
        List<Specification<Course>> parts = new ArrayList<>();
        parts.add(belongsTo(customerId));
        parts.add(notDeleted());

        if (request != null) {
            addIfPresent(parts, matches(request.getSearch()));
            addIfPresent(parts, inDepartment(departmentId));
            addIfPresent(parts, hasType(request.getCourseType()));
            addIfPresent(parts, hasStatus(request.getStatus()));
        }

        Specification<Course> combined = parts.get(0);
        for (int i = 1; i < parts.size(); i++) {
            combined = combined.and(parts.get(i));
        }
        return combined;
    }

    public static Specification<Course> belongsTo(Long customerId) {
        return (root, query, builder) -> builder.equal(root.get("customerId"), customerId);
    }

    public static Specification<Course> notDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("deletedAt"));
    }

    /** Code or title containing the term, case-insensitively. */
    public static Specification<Course> matches(String term) {
        if (term == null || term.isBlank()) {
            return null;
        }
        String pattern = "%" + term.trim().toLowerCase() + "%";
        return (root, query, builder) -> builder.or(
                builder.like(builder.lower(root.get("code")), pattern),
                builder.like(builder.lower(root.get("title")), pattern));
    }

    public static Specification<Course> inDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("departmentId"), departmentId);
    }

    public static Specification<Course> hasType(CourseType courseType) {
        if (courseType == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("courseType"), courseType);
    }

    public static Specification<Course> hasStatus(CourseStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    private static void addIfPresent(List<Specification<Course>> parts, Specification<Course> specification) {
        if (specification != null) {
            parts.add(specification);
        }
    }
}
