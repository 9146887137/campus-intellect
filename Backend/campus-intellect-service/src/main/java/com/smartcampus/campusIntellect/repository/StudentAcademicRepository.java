package com.smartcampus.campusIntellect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.model.StudentAcademic;
import com.smartcampus.campusIntellect.enums.AcademicStatus;
import com.smartcampus.campusIntellect.enums.PromotionStatus;

@Repository
@Transactional(readOnly = true)
public interface StudentAcademicRepository extends JpaRepository<StudentAcademic, Long> {
    
    Optional<StudentAcademic> findById(Long id);
    
    // Find all academic records for a student
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.student.id = :studentId ORDER BY sa.yearOfStudy ASC")
    List<StudentAcademic> findAllByStudentId(@Param("studentId") Long studentId);
    
    // Find current academic record for a student
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.student.id = :studentId AND sa.status = 'ENROLLED'")
    Optional<StudentAcademic> findCurrentByStudentId(@Param("studentId") Long studentId);
    
    // Find academic record for a specific year
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.student.id = :studentId AND sa.academicYear.id = :academicYearId")
    Optional<StudentAcademic> findByStudentIdAndAcademicYearId(
        @Param("studentId") Long studentId, 
        @Param("academicYearId") Long academicYearId
    );
    
    // Find all students in a specific academic year
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId")
    List<StudentAcademic> findAllByAcademicYearId(@Param("academicYearId") Long academicYearId);
    
    // Find all students in a department for a specific academic year
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.department.id = :departmentId AND sa.academicYear.id = :academicYearId")
    List<StudentAcademic> findAllByDepartmentIdAndAcademicYearId(
        @Param("departmentId") Long departmentId, 
        @Param("academicYearId") Long academicYearId
    );
    
    // Find students eligible for promotion
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.status = 'ENROLLED' AND sa.promotionStatus = 'PENDING'")
    List<StudentAcademic> findEligibleForPromotion(@Param("academicYearId") Long academicYearId);
    
    // Find students by promotion status
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.promotionStatus = :promotionStatus")
    List<StudentAcademic> findByAcademicYearIdAndPromotionStatus(
        @Param("academicYearId") Long academicYearId, 
        @Param("promotionStatus") PromotionStatus promotionStatus
    );
    
    // Find students by year of study
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.yearOfStudy = :yearOfStudy")
    List<StudentAcademic> findByAcademicYearIdAndYearOfStudy(
        @Param("academicYearId") Long academicYearId, 
        @Param("yearOfStudy") Integer yearOfStudy
    );
    
    // Find detained students
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.isDetained = true")
    List<StudentAcademic> findDetainedStudents(@Param("academicYearId") Long academicYearId);
    
    // Find promoted students
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.isPromoted = true")
    List<StudentAcademic> findPromotedStudents(@Param("academicYearId") Long academicYearId);
    
    // Find graduated students
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.isGraduated = true")
    List<StudentAcademic> findGraduatedStudents(@Param("academicYearId") Long academicYearId);
    
    // Count students by status
    @Query("SELECT COUNT(sa) FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.status = :status")
    Long countByAcademicYearIdAndStatus(
        @Param("academicYearId") Long academicYearId, 
        @Param("status") AcademicStatus status
    );
    
    // Get academic performance statistics
    @Query("SELECT AVG(sa.cgpa) FROM StudentAcademic sa WHERE sa.department.id = :departmentId AND sa.academicYear.id = :academicYearId")
    Double getAverageCgpaByDepartmentAndAcademicYear(
        @Param("departmentId") Long departmentId, 
        @Param("academicYearId") Long academicYearId
    );
    
    // Find students with low attendance
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.attendancePercentage < :minAttendance")
    List<StudentAcademic> findStudentsWithLowAttendance(
        @Param("academicYearId") Long academicYearId, 
        @Param("minAttendance") Double minAttendance
    );
    
    // Find students with backlogs
    @Query("SELECT sa FROM StudentAcademic sa WHERE sa.academicYear.id = :academicYearId AND sa.backlogCount > 0")
    List<StudentAcademic> findStudentsWithBacklogs(@Param("academicYearId") Long academicYearId);
}
