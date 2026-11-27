package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.PromotionRequestDto;
import com.smartcampus.campusIntellect.dto.PromotionResultDto;

public interface PromotionService {
    /**
     * Execute promotion for an academic year
     * Creates new academic records for eligible students
     */
    PromotionResultDto executePromotion(PromotionRequestDto request);
    
    /**
     * Simulate promotion without saving (dry-run)
     * Useful for preview before actual promotion
     */
    PromotionResultDto simulatePromotion(PromotionRequestDto request);
    
    /**
     * Promote a single student manually
     */
    PromotionResultDto promoteStudent(Long studentAcademicId, Long nextAcademicYearId);
    
    /**
     * Detain a student (hold promotion)
     */
    void detainStudent(Long studentAcademicId, String remarks);
    
    /**
     * Rollback promotion (in case of errors)
     * Only works if promotion was done recently
     */
    void rollbackPromotion(Long academicYearId);
}
