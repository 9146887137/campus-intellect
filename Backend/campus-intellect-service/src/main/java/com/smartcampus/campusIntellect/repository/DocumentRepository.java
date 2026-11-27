package com.smartcampus.campusIntellect.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.model.Document;

@Repository
@Transactional(readOnly = true)
public interface DocumentRepository extends JpaRepository<Document, Long> {
    
    Optional<Document> findById(Long id);
    
    @Query("SELECT d FROM Document d WHERE d.uniqueId = :uniqueId")
    Optional<Document> findByUniqueId(@Param("uniqueId") String uniqueId);
    
    @Query("SELECT d FROM Document d WHERE d.student.id = :studentId")
    List<Document> findAllByStudentId(@Param("studentId") Long studentId);
    
    @Query("SELECT d FROM Document d WHERE d.student.institution.id = :institutionId")
    List<Document> findAllByInstitutionId(@Param("institutionId") Long institutionId);
    
    /** Include students with dept from class when student.department is null */
    @Query("SELECT d FROM Document d WHERE d.student.department.id = :departmentId " +
           "OR (d.student.department IS NULL AND d.student.classInfo IS NOT NULL AND d.student.classInfo.department.id = :departmentId)")
    List<Document> findAllByDepartmentId(@Param("departmentId") Long departmentId);

    /** Include students with dept from class when student.department is null */
    @Query("SELECT d FROM Document d WHERE d.status = :status AND (d.student.department.id = :departmentId " +
           "OR (d.student.department IS NULL AND d.student.classInfo IS NOT NULL AND d.student.classInfo.department.id = :departmentId)) " +
           "ORDER BY d.createdTime DESC")
    List<Document> findAllByDepartmentIdAndStatus(@Param("departmentId") Long departmentId, @Param("status") com.smartcampus.campusIntellect.enums.DocumentStatus status);
    
    @Query("SELECT d FROM Document d WHERE d.status = :status AND d.student.institution.id = :institutionId")
    List<Document> findAllByStatusAndInstitutionId(@Param("status") com.smartcampus.campusIntellect.enums.DocumentStatus status, 
                                                     @Param("institutionId") Long institutionId);
    
    @Query("SELECT d FROM Document d WHERE d.hod.id = :hodId")
    List<Document> findAllByHodId(@Param("hodId") Long hodId);

    /** Update document status to HOD_APPROVED via query - avoids entity save and User.roles shared collection error */
    @Modifying
    @Transactional
    @Query("UPDATE Document d SET d.status = com.smartcampus.campusIntellect.enums.DocumentStatus.HOD_APPROVED, " +
           "d.hod = (SELECT t FROM Teacher t WHERE t.id = :hodId), d.hodApprovalReason = :reason, d.hodApprovedAt = :approvedAt " +
           "WHERE d.id = :documentId AND d.status = com.smartcampus.campusIntellect.enums.DocumentStatus.PENDING")
    int approveByHod(@Param("documentId") Long documentId, @Param("hodId") Long hodId, @Param("reason") String reason, @Param("approvedAt") LocalDateTime approvedAt);

    /** Update document status to HOD_REJECTED via query - avoids entity save and User.roles shared collection error */
    @Modifying
    @Transactional
    @Query("UPDATE Document d SET d.status = com.smartcampus.campusIntellect.enums.DocumentStatus.HOD_REJECTED, " +
           "d.hod = (SELECT t FROM Teacher t WHERE t.id = :hodId), d.hodApprovalReason = :reason, d.hodApprovedAt = :approvedAt " +
           "WHERE d.id = :documentId AND d.status = com.smartcampus.campusIntellect.enums.DocumentStatus.PENDING")
    int rejectByHod(@Param("documentId") Long documentId, @Param("hodId") Long hodId, @Param("reason") String reason, @Param("approvedAt") LocalDateTime approvedAt);

    /** Update document status to GENERATED (institute publish) via query - avoids entity save and rollback-only error */
    @Modifying
    @Transactional
    @Query("UPDATE Document d SET d.status = com.smartcampus.campusIntellect.enums.DocumentStatus.GENERATED, d.generatedAt = :generatedAt " +
           "WHERE d.id = :documentId AND d.status = com.smartcampus.campusIntellect.enums.DocumentStatus.HOD_APPROVED")
    int markAsGeneratedByUpdate(@Param("documentId") Long documentId, @Param("generatedAt") LocalDateTime generatedAt);

    /** Update document status to ISSUED via query - avoids entity save and rollback-only error */
    @Modifying
    @Transactional
    @Query("UPDATE Document d SET d.status = com.smartcampus.campusIntellect.enums.DocumentStatus.ISSUED, d.issuedAt = :issuedAt " +
           "WHERE d.id = :documentId AND d.status = com.smartcampus.campusIntellect.enums.DocumentStatus.GENERATED")
    int markAsIssuedByUpdate(@Param("documentId") Long documentId, @Param("issuedAt") LocalDateTime issuedAt);
}
