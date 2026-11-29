package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.Program;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data access for {@link Program}.
 *
 * <p>Owned by {@code ProgramService}; no other service injects it.
 */
@Repository("campusProgramRepository")
public interface ProgramRepository
        extends JpaRepository<Program, Long>, JpaSpecificationExecutor<Program> {

    /** One live programme of this institute, by public identifier. */
    Optional<Program> findByPublicIdAndCustomerIdAndDeletedAtIsNull(String publicId, Long customerId);

    /**
     * The live programmes of one department.
     *
     * <p>Used to answer "which students belong to this department": a student points at a
     * programme, and the programme points at the department.
     */
    List<Program> findByDepartmentIdAndCustomerIdAndDeletedAtIsNull(Long departmentId, Long customerId);

    /**
     * Whether this institute already uses a programme code.
     *
     * <p>Retired programmes release their code, as retired departments do: the row stays for
     * the students who took it, and the code is free for whatever replaces it.
     *
     * @param code       the code being claimed
     * @param customerId the institute, from the caller's token
     * @return true when a live programme holds it
     */
    boolean existsByCodeAndCustomerIdAndDeletedAtIsNull(String code, Long customerId);
}
