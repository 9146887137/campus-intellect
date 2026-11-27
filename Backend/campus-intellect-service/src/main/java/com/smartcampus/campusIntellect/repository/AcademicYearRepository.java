package com.smartcampus.campusIntellect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.model.AcademicYear;

@Repository
@Transactional(readOnly = true)
public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    
    Optional<AcademicYear> findById(Long id);
    
    @Query("SELECT a FROM AcademicYear a WHERE a.uniqueId = :uniqueId")
    AcademicYear findByUniqueId(@Param("uniqueId") String uniqueId);
    
    @Query("SELECT a FROM AcademicYear a WHERE a.institution.id = :institutionId")
    List<AcademicYear> findAllByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT a FROM AcademicYear a WHERE a.institution.id = :institutionId AND a.isActive = true")
    Optional<AcademicYear> findActiveByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT a FROM AcademicYear a WHERE a.institution.id = :institutionId AND a.isCurrent = true")
    Optional<AcademicYear> findCurrentByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT a FROM AcademicYear a WHERE a.institution.id = :institutionId AND a.yearLabel = :yearLabel")
    Optional<AcademicYear> findByInstitutionIdAndYearLabel(
        @Param("institutionId") Long institutionId, 
        @Param("yearLabel") String yearLabel
    );
    
    @Query("SELECT a FROM AcademicYear a WHERE a.institution.id = :institutionId AND a.promotionCompleted = false")
    List<AcademicYear> findPendingPromotionsByInstitutionId(@Param("institutionId") Long institutionId);
    
    @Query("SELECT a FROM AcademicYear a WHERE a.institution.id = :institutionId ORDER BY a.startDate DESC")
    List<AcademicYear> findAllByInstitutionIdOrderByStartDateDesc(@Param("institutionId") Long institutionId);
}
