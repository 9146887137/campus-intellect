package com.smartcampus.campusIntellect.repository;

import com.smartcampus.campusIntellect.model.StudentDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public interface StudentDocumentRepository extends JpaRepository<StudentDocument, Long> {
    
    @Query("SELECT sd FROM StudentDocument sd WHERE sd.student.id = :studentId")
    List<StudentDocument> findAllByStudentId(@Param("studentId") Long studentId);
    
    @Query("SELECT sd FROM StudentDocument sd WHERE sd.student.id = :studentId AND sd.documentType = :documentType")
    List<StudentDocument> findByStudentIdAndDocumentType(@Param("studentId") Long studentId, 
                                                          @Param("documentType") com.smartcampus.campusIntellect.enums.DocumentType documentType);
    
    @Query("SELECT sd FROM StudentDocument sd WHERE sd.id = :id")
    Optional<StudentDocument> findByLongId(@Param("id") Long id);
}
