package com.smartcampus.campusIntellect.repository;

import com.smartcampus.campusIntellect.model.EmergencySupport;
import com.smartcampus.campusIntellect.repository.projection.EmergencySupportProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public interface EmergencySupportRepository extends JpaRepository<EmergencySupport, Long> {

    @Modifying
    @Transactional
    @Query("UPDATE EmergencySupport e SET e.status = :status WHERE e.id = :id")
    int updateStatusById(@Param("id") Long id, @Param("status") String status);

    @Query("SELECT e.id as id, e.uniqueId as uniqueId, e.institution.id as institutionId, e.institution.name as institutionName, " +
            "e.institution.latitude as institutionLatitude, e.institution.longitude as institutionLongitude, " +
            "e.student.id as studentId, e.student.firstName as studentFirstName, e.student.lastName as studentLastName, " +
            "e.student.studentId as studentIdCode, e.student.user.id as studentUserId, e.title as title, e.description as description, " +
            "e.emergencyType as emergencyType, e.category as category, e.priority as priority, e.status as status, " +
            "e.latitude as latitude, e.longitude as longitude, e.locationAddress as locationAddress, e.mapLink as mapLink, " +
            "e.commentText as commentText, e.dueDate as dueDate, e.createdTime as createdTime " +
            "FROM EmergencySupport e WHERE e.id = :id")
    Optional<EmergencySupportProjection> findProjectionById(@Param("id") Long id);

    @Query("SELECT e FROM EmergencySupport e WHERE e.institution.id = :institutionId ORDER BY e.createdTime DESC")
    List<EmergencySupport> findAllByInstitutionId(@Param("institutionId") Long institutionId);

    @Query("SELECT e FROM EmergencySupport e WHERE e.institution.id = :institutionId AND e.category = :category ORDER BY e.createdTime DESC")
    List<EmergencySupport> findAllByInstitutionIdAndCategory(@Param("institutionId") Long institutionId, @Param("category") String category);

    @Query("SELECT e FROM EmergencySupport e WHERE e.student.id = :studentId ORDER BY e.createdTime DESC")
    List<EmergencySupport> findAllByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT e FROM EmergencySupport e WHERE e.institution.id = :institutionId AND e.student.id = :studentId ORDER BY e.createdTime DESC")
    List<EmergencySupport> findAllByInstitutionIdAndStudentId(@Param("institutionId") Long institutionId, @Param("studentId") Long studentId);

    @Query("SELECT e FROM EmergencySupport e WHERE e.institution.id = :institutionId AND e.student.department.id = :departmentId ORDER BY e.createdTime DESC")
    List<EmergencySupport> findAllByInstitutionIdAndStudentDepartmentId(@Param("institutionId") Long institutionId, @Param("departmentId") Long departmentId);

    @Query("SELECT e FROM EmergencySupport e WHERE e.institution.id = :institutionId AND e.student.department.id = :departmentId AND e.category = :category ORDER BY e.createdTime DESC")
    List<EmergencySupport> findAllByInstitutionIdAndStudentDepartmentIdAndCategory(@Param("institutionId") Long institutionId, @Param("departmentId") Long departmentId, @Param("category") String category);
}
