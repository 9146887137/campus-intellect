package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.enums.FeeType;
import com.smartcampus.campusIntellect.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentFeeItemDto {
    private Long id;
    private Long studentId;
    private String studentCode;
    private String studentName;
    private String feeType;
    private String feeName;
    private BigDecimal amount;
    private BigDecimal paidAmount;
    private BigDecimal dueAmount;
    private LocalDate dueDate;
    private PaymentStatus paymentStatus;
    private Integer academicYear;
    private String semester;
    private LocalDate paymentDate;
    private String paymentMode;
    private String transactionId;
    private String receiptNumber;

    /** Constructor for JPQL SELECT new - accepts enums, converts to string for feeType */
    public StudentFeeItemDto(Long id, Long studentId, String studentCode, String studentName,
            FeeType feeType, String feeName, BigDecimal amount, BigDecimal paidAmount, BigDecimal dueAmount,
            LocalDate dueDate, PaymentStatus paymentStatus, Integer academicYear, String semester,
            LocalDate paymentDate, String paymentMode, String transactionId, String receiptNumber) {
        this.id = id;
        this.studentId = studentId;
        this.studentCode = studentCode;
        this.studentName = studentName;
        this.feeType = feeType != null ? feeType.name() : null;
        this.feeName = feeName;
        this.amount = amount;
        this.paidAmount = paidAmount;
        this.dueAmount = dueAmount;
        this.dueDate = dueDate;
        this.paymentStatus = paymentStatus;
        this.academicYear = academicYear;
        this.semester = semester;
        this.paymentDate = paymentDate;
        this.paymentMode = paymentMode;
        this.transactionId = transactionId;
        this.receiptNumber = receiptNumber;
    }
}
