package com.smartcampus.campusIntellect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.model.TeacherBusinessUnit;

public interface TeacherBusinessUnitRepository extends JpaRepository<TeacherBusinessUnit, Long> {
    
    /**
     * Find all members of a teacher group
     * @param groupId the teacher group id
     * @return list of teacher business units
     */
    @Query("SELECT tbu FROM TeacherBusinessUnit tbu WHERE tbu.teacherGroup.id = :groupId")
    List<TeacherBusinessUnit> findAllByGroupId(@Param("groupId") Long groupId);
    
    /**
     * Find all groups a teacher belongs to
     * @param teacherId the teacher id
     * @return list of teacher business units
     */
    @Query("SELECT tbu FROM TeacherBusinessUnit tbu WHERE tbu.teacher.id = :teacherId")
    List<TeacherBusinessUnit> findAllByTeacherId(@Param("teacherId") Long teacherId);
    
    /**
     * Check if teacher is already in group
     * @param teacherId the teacher id
     * @param groupId the group id
     * @return true if exists
     */
    @Query("SELECT COUNT(tbu) > 0 FROM TeacherBusinessUnit tbu WHERE tbu.teacher.id = :teacherId AND tbu.teacherGroup.id = :groupId")
    boolean existsByTeacherIdAndGroupId(@Param("teacherId") Long teacherId, @Param("groupId") Long groupId);
}

