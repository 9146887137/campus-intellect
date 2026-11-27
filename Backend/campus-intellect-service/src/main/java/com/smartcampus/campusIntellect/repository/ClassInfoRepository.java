package com.smartcampus.campusIntellect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.model.ClassInfo;
import org.springframework.data.jpa.repository.JpaRepository;

@Repository
@Transactional(readOnly = true)
public interface ClassInfoRepository extends JpaRepository<ClassInfo, Long> {
    
    Optional<ClassInfo> findById(Long id);
    
    @Query("SELECT c FROM ClassInfo c WHERE c.uniqueId = :uniqueId")
    ClassInfo findByUniqueId(@Param("uniqueId") String uniqueId);
    
    @Query("SELECT c FROM ClassInfo c WHERE c.institution.id = :institutionId")
    List<ClassInfo> findAllByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT c FROM ClassInfo c WHERE c.department.id = :departmentId")
    List<ClassInfo> findAllByDepartmentId(@Param("departmentId") Long departmentId);
    
    @Query("SELECT c FROM ClassInfo c WHERE c.classTeacher.id = :teacherId")
    List<ClassInfo> findAllByClassTeacherId(@Param("teacherId") Long teacherId);
    
    @Query("SELECT c FROM ClassInfo c WHERE c.id = :id")
    java.util.Optional<ClassInfo> findByLongId(@Param("id") Long id);
}
