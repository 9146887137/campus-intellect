package com.smartcampus.campusIntellect.campus.specification;

import com.smartcampus.campusIntellect.campus.dto.StudentSearchRequest;
import com.smartcampus.campusIntellect.campus.model.Student;
import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * The filters the student list can be narrowed by.
 *
 * <p>A student has no department column: they belong to a programme, and the programme belongs to
 * a department. {@link #inPrograms} is how a department's students are found - the service
 * resolves the department's programmes first and passes their ids in.
 */
public final class StudentSpecification {

    /** Properties a caller may sort by. Anything else falls back to admission number. */
    public static final Set<String> SORTABLE = Set.of(
            "admissionNumber", "enrollmentNumber", "rollNumber", "admissionDate", "status", "createdTime");

    private StudentSpecification() {
        // Specifications only; nothing to construct.
    }

    /**
     * Builds the whole query from a search request.
     *
     * @param request    the filters, any of which may be null
     * @param customerId the institute, from the caller's token
     * @param programIds the programmes to restrict to, already resolved from the department or
     *                   programme the request named; null when it named neither, and empty when
     *                   it named one that has no programmes
     * @return the specification to run
     */
    public static Specification<Student> from(StudentSearchRequest request, Long customerId,
                                              Collection<Long> programIds) {
        List<Specification<Student>> parts = new ArrayList<>();
        parts.add(belongsTo(customerId));

        if (request != null) {
            addIfPresent(parts, matches(request.getSearch()));
            addIfPresent(parts, hasStatus(request.getStatus()));
        }
        addIfPresent(parts, inPrograms(programIds));

        Specification<Student> combined = parts.get(0);
        for (int i = 1; i < parts.size(); i++) {
            combined = combined.and(parts.get(i));
        }
        return combined;
    }

    public static Specification<Student> belongsTo(Long customerId) {
        return (root, query, builder) -> builder.equal(root.get("customerId"), customerId);
    }

    /** Admission, enrolment or roll number containing the term, case-insensitively. */
    public static Specification<Student> matches(String term) {
        if (term == null || term.isBlank()) {
            return null;
        }
        String pattern = "%" + term.trim().toLowerCase() + "%";
        return (root, query, builder) -> builder.or(
                builder.like(builder.lower(root.get("admissionNumber")), pattern),
                builder.like(builder.lower(root.get("enrollmentNumber")), pattern),
                builder.like(builder.lower(root.get("rollNumber")), pattern));
    }

    /**
     * Students on one of these programmes.
     *
     * <p>An empty collection is not "no filter": it means the department or programme named has
     * nothing under it, and the honest answer is no students rather than all of them.
     *
     * @param programIds the programmes, or null when none was named
     */
    public static Specification<Student> inPrograms(Collection<Long> programIds) {
        if (programIds == null) {
            return null;
        }
        if (programIds.isEmpty()) {
            return (root, query, builder) -> builder.disjunction();
        }
        return (root, query, builder) -> root.get("programId").in(programIds);
    }

    public static Specification<Student> hasStatus(StudentStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    private static void addIfPresent(List<Specification<Student>> parts, Specification<Student> specification) {
        if (specification != null) {
            parts.add(specification);
        }
    }
}
