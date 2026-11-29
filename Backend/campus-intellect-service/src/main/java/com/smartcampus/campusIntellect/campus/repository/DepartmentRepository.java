package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Data access for {@link Department}.
 *
 * <p>Owned by {@code DepartmentService}; no other service injects it. Anything else that needs a
 * department asks that service.
 *
 * <p>{@code JpaSpecificationExecutor} is what makes the dynamic search possible: the filters are
 * composed as a {@code Specification} rather than as one query method per combination, which is
 * how a list with five optional filters would otherwise need thirty-two of them.
 */
@Repository("campusDepartmentRepository")
public interface DepartmentRepository
        extends JpaRepository<Department, Long>, JpaSpecificationExecutor<Department> {

    /**
     * One live department of this institute, by its public identifier.
     *
     * @param publicId   the identifier the API exposes
     * @param customerId the institute, from the caller's token
     * @return the department, if this institute has one with that id
     */
    Optional<Department> findByPublicIdAndCustomerIdAndDeletedAtIsNull(String publicId, Long customerId);

    /**
     * One live department of this institute, by database id.
     *
     * <p>Scoped by institute deliberately: a bare findById would let one institute read another's
     * department by guessing a number.
     */
    Optional<Department> findByIdAndCustomerIdAndDeletedAtIsNull(Long id, Long customerId);

    /**
     * Several live departments of this institute, by database id.
     *
     * <p>Used to fill in the parent of every row on a page in one query, rather than one query
     * per row.
     *
     * @param ids        the database ids wanted
     * @param customerId the institute, from the caller's token
     * @return those of the ids this institute owns and has not retired
     */
    List<Department> findByIdInAndCustomerIdAndDeletedAtIsNull(Collection<Long> ids, Long customerId);

    /**
     * Whether this institute already uses a code.
     *
     * <p>Used before insert. The unique constraint is the real guard; this turns the resulting
     * database error into a readable message before it happens.
     */
    boolean existsByCodeAndCustomerIdAndDeletedAtIsNull(String code, Long customerId);

    /** The same check when updating, ignoring the row being updated. */
    boolean existsByCodeAndCustomerIdAndIdNotAndDeletedAtIsNull(String code, Long customerId, Long id);
}
