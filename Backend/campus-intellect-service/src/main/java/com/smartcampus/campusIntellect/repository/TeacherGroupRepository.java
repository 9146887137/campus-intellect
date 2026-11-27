package com.smartcampus.campusIntellect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.model.TeacherGroup;

public interface TeacherGroupRepository extends JpaRepository<TeacherGroup, Long> {
    
    /**
     * Find all active teacher groups by institution
     * @param institutionId the institution id
     * @return list of active teacher groups
     */
    @Query("SELECT tg FROM TeacherGroup tg WHERE tg.institution.id = :institutionId AND tg.status = 'ACTIVE'")
    List<TeacherGroup> findAllActiveByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT tg FROM TeacherGroup tg WHERE tg.institution.id = :institutionId")
    List<TeacherGroup> findAllByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT tg FROM TeacherGroup tg WHERE tg.department.id = :departmentId")
    List<TeacherGroup> findAllByDepartmentId(@Param("departmentId") Long departmentId);
    
    @Query("SELECT tg FROM TeacherGroup tg WHERE tg.institution.id = :institutionId AND tg.department.id = :departmentId")
    List<TeacherGroup> findAllByInstitutionIdAndDepartmentId(@Param("institutionId") Long institutionId, @Param("departmentId") Long departmentId);
}

