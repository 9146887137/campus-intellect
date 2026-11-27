package com.smartcampus.campusIntellect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;

@Repository
@Transactional(readOnly = true)
public interface StudentRepository extends JpaRepository<Student, Long> {
    
    Optional<Student> findById(Long id);
    
    @Query("SELECT s FROM Student s WHERE s.uniqueId = :uniqueId")
    Student findByUniqueId(@Param("uniqueId") String uniqueId);
    
    @Query("SELECT s FROM Student s WHERE s.studentId = :studentId")
    Student findByStudentId(@Param("studentId") String studentId);
    
    @Query("SELECT s FROM Student s WHERE s.institution.id = :institutionId")
    List<Student> findAllByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT s FROM Student s WHERE s.classInfo.id = :classId")
    List<Student> findAllByClassId(@Param("classId") Long classId);
    
    @Query("SELECT s FROM Student s WHERE s.institution.id = :institutionId AND s.classInfo.department.id = :departmentId")
    List<Student> findAllByInstitutionIdAndDepartmentId(@Param("institutionId") Long institutionId, @Param("departmentId") Long departmentId);
    
    boolean existsByStudentId(String studentId);
    
    boolean existsByUniqueId(String uniqueId);
    
    @Query("SELECT s FROM Student s WHERE LOWER(s.email) = LOWER(:email)")
    Optional<Student> findByEmail(@Param("email") String email);

    @Query("SELECT s FROM Student s WHERE s.user.id = :userId")
    Optional<Student> findByUserId(@Param("userId") Long userId);

    @Query("SELECT s.id FROM Student s WHERE s.user.id = :userId")
    Optional<Long> findStudentIdByUserId(@Param("userId") Long userId);

    @Query("SELECT s.user.id FROM Student s WHERE s.id = :studentId")
    Optional<Long> findUserIdByStudentId(@Param("studentId") Long studentId);
}
