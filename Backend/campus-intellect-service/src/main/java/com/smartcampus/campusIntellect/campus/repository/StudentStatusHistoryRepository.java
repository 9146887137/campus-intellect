package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.StudentStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data access for {@link StudentStatusHistory}.
 *
 * <p>Append-only by intention: the service that changes a student's status writes a row, and
 * nothing updates one. A trail that can be edited is not a trail.
 */
@Repository("campusStudentStatusHistoryRepository")
public interface StudentStatusHistoryRepository extends JpaRepository<StudentStatusHistory, Long> {

    List<StudentStatusHistory> findByCustomerIdAndStudentIdOrderByEffectiveDateDesc(
            Long customerId, Long studentId);
}
