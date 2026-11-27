package com.smartcampus.campusIntellect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

@Repository
@Transactional(readOnly = true)
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    
    Optional<Subject> findById(Long id);
    
    @Query("SELECT s FROM Subject s WHERE s.uniqueId = :uniqueId")
    Subject findByUniqueId(@Param("uniqueId") String uniqueId);
    
    @Query("SELECT s FROM Subject s WHERE s.classInfo.id = :classId")
    List<Subject> findAllByClassId(@Param("classId") Long classId);
}
