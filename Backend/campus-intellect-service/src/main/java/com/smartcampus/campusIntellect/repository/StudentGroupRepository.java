package com.smartcampus.campusIntellect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.smartcampus.campusIntellect.model.StudentGroup;
import org.springframework.data.jpa.repository.JpaRepository;

@Repository
public interface StudentGroupRepository extends JpaRepository<StudentGroup, Long> {
    
    @Query("SELECT sg FROM StudentGroup sg WHERE sg.institution.id = :institutionId")
    List<StudentGroup> findAllByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT sg FROM StudentGroup sg WHERE sg.department.id = :departmentId")
    List<StudentGroup> findAllByDepartmentId(@Param("departmentId") Long departmentId);
    
    @Query("SELECT sg FROM StudentGroup sg WHERE sg.subject.id = :subjectId")
    List<StudentGroup> findAllBySubjectId(@Param("subjectId") Long subjectId);
    
    @Query("SELECT sg FROM StudentGroup sg WHERE sg.classInfo.id = :classId")
    List<StudentGroup> findAllByClassId(@Param("classId") Long classId);
    
    @Query("SELECT DISTINCT sg FROM StudentGroup sg JOIN sg.members m WHERE m.student.id = :studentId AND sg.status = 'ACTIVE'")
    List<StudentGroup> findAllByStudentId(@Param("studentId") Long studentId);
    
    @Query("SELECT sg FROM StudentGroup sg WHERE sg.institution.id = :institutionId AND sg.department.id = :departmentId")
    List<StudentGroup> findAllByInstitutionIdAndDepartmentId(@Param("institutionId") Long institutionId, @Param("departmentId") Long departmentId);
}
