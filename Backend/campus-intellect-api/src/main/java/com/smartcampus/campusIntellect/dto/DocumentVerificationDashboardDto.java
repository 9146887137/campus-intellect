package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.util.List;

@Data
public class DocumentVerificationDashboardDto {
    // Overall Statistics
    private Long totalDocuments;
    private Long verifiedDocuments;
    private Long pendingVerification;
    private Long rejectedDocuments;
    private Long expiredDocuments;
    
    // Verification Status Chart
    private DocumentStatusChartDto statusChart;
    
    // Document Type Breakdown
    private List<DocumentTypeStatsDto> documentTypeStats;
    
    // Pending Verification List
    private List<PendingDocumentDto> pendingDocuments;
    
    // Department-wise breakdown
    private List<DepartmentDocumentStatsDto> departmentStats;
    
    // Recent Verifications
    private List<DocumentVerificationActivityDto> recentVerifications;
    
    // Time-based trends
    private List<VerificationTrendDto> weeklyTrends;
    private List<VerificationTrendDto> monthlyTrends;
    
    // Expiring Soon (next 30 days)
    private List<ExpiringDocumentDto> expiringSoon;
    private Long expiringSoonCount;
}
