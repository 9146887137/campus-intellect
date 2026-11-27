package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class AccountingDashboardDto {
    // Financial Overview
    private BigDecimal totalFeesAmount;
    private BigDecimal collectedFeesAmount;
    private BigDecimal pendingFeesAmount;
    private BigDecimal partialFeesAmount;
    private BigDecimal refundedFeesAmount;
    
    // Collection Statistics
    private Long totalFeeRecords;
    private Long paidFeeRecords;
    private Long pendingFeeRecords;
    private Long partialFeeRecords;
    
    // Percentage calculations
    private Double collectionPercentage;
    private Double pendingPercentage;
    
    // Payment Mode Breakdown
    private List<PaymentModeStatsDto> paymentModeStats;
    
    // Fee Type Breakdown
    private List<FeeTypeStatsDto> feeTypeStats;
    
    // Department-wise fees
    private List<DepartmentFeesStatsDto> departmentFeesStats;
    
    // Recent Transactions
    private List<FeeTransactionDto> recentTransactions;
    
    // Time-based trends
    private List<FeesTrendDto> monthlyCollectionTrends;
    private List<FeesTrendDto> weeklyCollectionTrends;
    
    // Overdue fees
    private List<OverdueFeeDto> overdueFees;
    private BigDecimal totalOverdueAmount;
    private Long overdueCount;
}
