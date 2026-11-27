package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.smartcampus.campusIntellect.enums.FeeType;
import com.smartcampus.campusIntellect.enums.PaymentStatus;

@Data
public class FeesDetailsDto {
    
    private Long id; // For updates
    
    @NotNull(message = "Fee type is required")
    private FeeType feeType;
    
    @NotNull(message = "Fee name is required")
    private String feeName;
    
    @NotNull(message = "Amount is required")
    private BigDecimal amount;
    
    private BigDecimal discountAmount = BigDecimal.ZERO;
    
    private BigDecimal discountPercentage;
    
    @NotNull(message = "Final amount is required")
    private BigDecimal finalAmount;
    
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;
    
    private BigDecimal paidAmount = BigDecimal.ZERO;
    
    private BigDecimal dueAmount;
    
    private LocalDate dueDate;
    
    private LocalDate paymentDate;
    
    private String paymentMode;
    
    private String transactionId;
    
    private String receiptNumber;
    
    private Integer academicYear;
    
    private String semester;
    
    private String remarks;
    
    private Boolean isRefundable = false;
}
