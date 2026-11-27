package com.smartcampus.campusIntellect.repository;

import com.smartcampus.campusIntellect.model.EmergencySupportDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@org.springframework.stereotype.Repository
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public interface EmergencySupportDocumentRepository extends JpaRepository<EmergencySupportDocument, Long> {

    @Query("SELECT COUNT(d) FROM EmergencySupportDocument d WHERE d.emergencySupport.id = :supportId")
    long countByEmergencySupportId(@Param("supportId") Long supportId);
}
