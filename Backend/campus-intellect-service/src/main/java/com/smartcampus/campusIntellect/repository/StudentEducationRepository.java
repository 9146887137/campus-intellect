package com.smartcampus.campusIntellect.repository;

import com.smartcampus.campusIntellect.model.StudentEducation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public interface StudentEducationRepository extends JpaRepository<StudentEducation, Long> {
    
    @Query("SELECT se FROM StudentEducation se WHERE se.student.id = :studentId")
    List<StudentEducation> findAllByStudentId(@Param("studentId") Long studentId);
    
    @Query("SELECT se FROM StudentEducation se WHERE se.student.id = :studentId AND se.educationType = :educationType")
    Optional<StudentEducation> findByStudentIdAndEducationType(@Param("studentId") Long studentId, 
                                                               @Param("educationType") com.smartcampus.campusIntellect.enums.EducationType educationType);
    
    @Query("SELECT se FROM StudentEducation se WHERE se.id = :id")
    Optional<StudentEducation> findByLongId(@Param("id") Long id);
}
