package com.smartcampus.campusIntellect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.model.AttendanceSession;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {

    @Query("SELECT s FROM AttendanceSession s WHERE s.institution.id = :institutionId ORDER BY s.name")
    List<AttendanceSession> findByInstitutionId(@Param("institutionId") Long institutionId);

    @Query("SELECT s FROM AttendanceSession s WHERE s.id = :id AND s.institution.id = :institutionId")
    Optional<AttendanceSession> findByIdAndInstitutionId(@Param("id") Long id, @Param("institutionId") Long institutionId);
}
