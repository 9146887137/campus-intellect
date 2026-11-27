package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class FeeTransactionDto {
    private Long feeId;
    private Long studentId;
    private String studentCode;
    private String studentName;
    private String feeType;
    private String feeName;
    private BigDecimal amount;
    private BigDecimal paidAmount;
    private String paymentMode;
    private String paymentStatus;
    private LocalDate paymentDate;
    private String transactionId;
    private String receiptNumber;
    private String departmentName;
}
