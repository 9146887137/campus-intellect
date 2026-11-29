package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.StudentPriorEducation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data access for {@link StudentPriorEducation}.
 *
 * <p>Owned by {@code StudentService}: a qualification belongs to the student it is about, and
 * nothing reads these rows without reading that student first.
 */
@Repository("campusStudentPriorEducationRepository")
public interface StudentPriorEducationRepository extends JpaRepository<StudentPriorEducation, Long> {

    /** What one student studied before, earliest qualification first. */
    List<StudentPriorEducation> findByCustomerIdAndStudentIdOrderByPassingYearAsc(
            Long customerId, Long studentId);

    void deleteByCustomerIdAndStudentId(Long customerId, Long studentId);
}
