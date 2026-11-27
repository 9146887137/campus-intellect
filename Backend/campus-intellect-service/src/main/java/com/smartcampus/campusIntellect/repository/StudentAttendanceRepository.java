package com.smartcampus.campusIntellect.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.model.StudentAttendance;

public interface StudentAttendanceRepository extends JpaRepository<StudentAttendance, Long> {

    @Query("SELECT a FROM StudentAttendance a WHERE a.student.id = :studentId AND a.attendanceDate = :date AND ((:sessionId IS NULL AND a.session IS NULL) OR (a.session.id = :sessionId))")
    Optional<StudentAttendance> findByStudentAndDateAndSession(
            @Param("studentId") Long studentId,
            @Param("date") LocalDate date,
            @Param("sessionId") Long sessionId);

    @Query("SELECT a FROM StudentAttendance a WHERE a.student.id = :studentId AND a.attendanceDate BETWEEN :start AND :end ORDER BY a.attendanceDate DESC")
    List<StudentAttendance> findByStudentAndDateRange(
            @Param("studentId") Long studentId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    @Query("SELECT a FROM StudentAttendance a WHERE a.student.institution.id = :institutionId AND a.attendanceDate = :date ORDER BY a.checkInTime")
    List<StudentAttendance> findByInstitutionAndDate(
            @Param("institutionId") Long institutionId,
            @Param("date") LocalDate date);

    @Query("SELECT a FROM StudentAttendance a WHERE a.session.id = :sessionId AND a.attendanceDate = :date ORDER BY a.checkInTime")
    List<StudentAttendance> findBySessionAndDate(
            @Param("sessionId") Long sessionId,
            @Param("date") LocalDate date);

    @Query("SELECT COUNT(a) FROM StudentAttendance a WHERE a.student.id = :studentId AND a.attendanceDate BETWEEN :start AND :end")
    long countByStudentAndDateRange(
            @Param("studentId") Long studentId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    @Query("SELECT a.attendanceDate, COUNT(a) FROM StudentAttendance a WHERE a.student.institution.id = :institutionId AND a.attendanceDate BETWEEN :start AND :end GROUP BY a.attendanceDate ORDER BY a.attendanceDate")
    List<Object[]> findDailyCountsByInstitutionAndDateRange(
            @Param("institutionId") Long institutionId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);
}
