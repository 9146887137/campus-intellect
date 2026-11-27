package com.smartcampus.campusIntellect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.repository.generic.GenericRepository;

public interface TeacherRepository extends GenericRepository<Teacher>{

    /**
     * Retrieves all teacher ids by department id.
     * @param departmentId the department id
     * @return list of teacher ids
     */
    List<String> findAllTeacherIdsByDepartmentId(Long departmentId);
    
    /**
     * Retrieves all teacher ids for a given institute id across departments.
     * @param instituteId the id of the institute
     * @return list of teacher ids for the specified institute
     */
    @Query("SELECT t.teacherId FROM Teacher t WHERE t.institution.id = :instituteId")
    List<String> findAllTeacherIdsByInstituteId(@Param("instituteId") Long instituteId);
    
    /**
     * Find teacher by Long ID (for compatibility with Long IDs)
     * @param id the teacher id
     * @return optional teacher
     */
    @Query("SELECT t FROM Teacher t WHERE t.id = :id")
    java.util.Optional<Teacher> findByLongId(@Param("id") Long id);
    
    /**
     * Find all teachers by institution id
     * @param institutionId the institution id
     * @return list of teachers
     */
    @Query("SELECT t FROM Teacher t WHERE t.institution.id = :institutionId")
    List<Teacher> findAllByInstitutionId(@Param("institutionId") Long institutionId);

    /**
     * Teachers available for department assignment: unassigned (department null) or already in the given department.
     * Excludes teachers assigned to other departments.
     */
    @Query("SELECT t FROM Teacher t WHERE t.institution.id = :institutionId AND (t.department IS NULL OR t.department.id = :departmentId)")
    List<Teacher> findAvailableForDepartmentAssignment(@Param("institutionId") Long institutionId, @Param("departmentId") Long departmentId);

    @Query("SELECT t FROM Teacher t WHERE t.institution.id = :institutionId AND t.department IS NULL")
    List<Teacher> findUnassignedByInstitutionId(@Param("institutionId") Long institutionId);

    @Query("SELECT t FROM Teacher t WHERE t.institution.id = :institutionId AND t.department.id = :departmentId")
    List<Teacher> findAllByInstitutionIdAndDepartmentId(@Param("institutionId") Long institutionId, @Param("departmentId") Long departmentId);
    
    @Query("SELECT t FROM Teacher t WHERE t.institution.id = :instituteId")
    List<Teacher> findAllByInstituteId(@Param("instituteId") Long instituteId);

    @Query("SELECT t FROM Teacher t WHERE t.email = :email")
    java.util.Optional<Teacher> findByEmail(@Param("email") String email);

    @Query("SELECT t FROM Teacher t WHERE LOWER(t.email) = LOWER(:email)")
    java.util.Optional<Teacher> findByEmailIgnoreCase(@Param("email") String email);

    /** Get user ID by teacher ID without loading User (prevents shared collection error) */
    @Query("SELECT t.user.id FROM Teacher t WHERE t.id = :teacherId AND t.user IS NOT NULL")
    java.util.Optional<Long> findUserIdByTeacherId(@Param("teacherId") Long teacherId);

    @Query("SELECT t FROM Teacher t WHERE t.user IS NOT NULL AND t.user.id = :userId")
    java.util.Optional<Teacher> findByUserId(@Param("userId") Long userId);
}
