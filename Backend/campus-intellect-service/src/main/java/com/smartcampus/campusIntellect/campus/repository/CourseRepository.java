package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Data access for {@link Course}.
 *
 * <p>Owned by {@code CourseService}; no other service injects it.
 */
@Repository("campusCourseRepository")
public interface CourseRepository
        extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    /** One live course of this institute, by public identifier. */
    Optional<Course> findByPublicIdAndCustomerIdAndDeletedAtIsNull(String publicId, Long customerId);
}
