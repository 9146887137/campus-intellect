package com.smartcampus.campusIntellect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.model.StudentBusinessUnit;

public interface StudentBusinessUnitRepository extends JpaRepository<StudentBusinessUnit, Long> {
    
    @Query("SELECT sbu FROM StudentBusinessUnit sbu WHERE sbu.studentGroup.id = :groupId")
    List<StudentBusinessUnit> findAllByGroupId(@Param("groupId") Long groupId);
    
    @Query("SELECT sbu FROM StudentBusinessUnit sbu WHERE sbu.student.id = :studentId")
    List<StudentBusinessUnit> findAllByStudentId(@Param("studentId") Long studentId);
    
    @Query("SELECT COUNT(sbu) > 0 FROM StudentBusinessUnit sbu WHERE sbu.student.id = :studentId AND sbu.studentGroup.id = :groupId")
    boolean existsByStudentIdAndGroupId(@Param("studentId") Long studentId, @Param("groupId") Long groupId);
}
