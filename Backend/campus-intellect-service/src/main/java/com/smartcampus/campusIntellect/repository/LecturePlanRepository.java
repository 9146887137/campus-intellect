package com.smartcampus.campusIntellect.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.model.LecturePlan;

public interface LecturePlanRepository extends JpaRepository<LecturePlan, Long> {

    @Query("SELECT DISTINCT lp FROM LecturePlan lp LEFT JOIN FETCH lp.subtasks WHERE lp.institution.id = :institutionId "
            + "AND lp.lectureDate BETWEEN :start AND :end")
    List<LecturePlan> findByInstitutionAndDateRangeWithSubtasks(@Param("institutionId") Long institutionId,
            @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT DISTINCT lp FROM LecturePlan lp LEFT JOIN FETCH lp.subtasks WHERE lp.institution.id = :institutionId "
            + "AND lp.classInfo.id = :classId AND lp.lectureDate BETWEEN :start AND :end")
    List<LecturePlan> findByInstitutionClassAndDateRangeWithSubtasks(@Param("institutionId") Long institutionId,
            @Param("classId") Long classId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT DISTINCT lp FROM LecturePlan lp LEFT JOIN FETCH lp.subtasks WHERE lp.assignedTeacher.id = :teacherId "
            + "AND lp.lectureDate BETWEEN :start AND :end")
    List<LecturePlan> findByTeacherAndDateRangeWithSubtasks(@Param("teacherId") Long teacherId,
            @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT DISTINCT lp FROM LecturePlan lp LEFT JOIN FETCH lp.subtasks WHERE lp.assignedTeacher.id = :teacherId "
            + "AND (:classId IS NULL OR lp.classInfo.id = :classId) "
            + "AND lp.lectureDate BETWEEN :start AND :end")
    List<LecturePlan> findByTeacherClassAndDateRangeWithSubtasks(@Param("teacherId") Long teacherId,
            @Param("classId") Long classId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT DISTINCT lp FROM LecturePlan lp LEFT JOIN FETCH lp.subtasks WHERE lp.id = :id")
    java.util.Optional<LecturePlan> findByIdWithSubtasks(@Param("id") Long id);
}
