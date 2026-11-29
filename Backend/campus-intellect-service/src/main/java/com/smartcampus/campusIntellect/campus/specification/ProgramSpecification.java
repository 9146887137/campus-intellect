package com.smartcampus.campusIntellect.campus.specification;

import com.smartcampus.campusIntellect.campus.dto.ProgramSearchRequest;
import com.smartcampus.campusIntellect.campus.model.Program;
import com.smartcampus.campusIntellect.campus.model.ProgramLevel;
import com.smartcampus.campusIntellect.campus.model.ProgramStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The filters the programme list can be narrowed by.
 *
 * <p>The institute and the soft-delete marker are always applied: they are not filters a caller
 * chooses, they are what keeps one institute out of another's rows and retired programmes out of
 * every list.
 */
public final class ProgramSpecification {

    /** Properties a caller may sort by. Anything else falls back to name. */
    public static final Set<String> SORTABLE = Set.of(
            "name", "code", "level", "status", "createdTime", "modifiedTime");

    private ProgramSpecification() {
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
    public static Specification<Program> from(ProgramSearchRequest request, Long customerId, Long departmentId) {
        List<Specification<Program>> parts = new ArrayList<>();
        parts.add(belongsTo(customerId));
        parts.add(notDeleted());

        if (request != null) {
            addIfPresent(parts, matches(request.getSearch()));
            addIfPresent(parts, inDepartment(departmentId));
            addIfPresent(parts, hasLevel(request.getLevel()));
            addIfPresent(parts, hasStatus(request.getStatus()));
        }

        Specification<Program> combined = parts.get(0);
        for (int i = 1; i < parts.size(); i++) {
            combined = combined.and(parts.get(i));
        }
        return combined;
    }

    public static Specification<Program> belongsTo(Long customerId) {
        return (root, query, builder) -> builder.equal(root.get("customerId"), customerId);
    }

    public static Specification<Program> notDeleted() {
        return (root, query, builder) -> builder.isNull(root.get("deletedAt"));
    }

    /** Code or name containing the term, case-insensitively. */
    public static Specification<Program> matches(String term) {
        if (term == null || term.isBlank()) {
            return null;
        }
        String pattern = "%" + term.trim().toLowerCase() + "%";
        return (root, query, builder) -> builder.or(
                builder.like(builder.lower(root.get("code")), pattern),
                builder.like(builder.lower(root.get("name")), pattern));
    }

    public static Specification<Program> inDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("departmentId"), departmentId);
    }

    public static Specification<Program> hasLevel(ProgramLevel level) {
        if (level == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("level"), level);
    }

    public static Specification<Program> hasStatus(ProgramStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    private static void addIfPresent(List<Specification<Program>> parts, Specification<Program> specification) {
        if (specification != null) {
            parts.add(specification);
        }
    }
}
