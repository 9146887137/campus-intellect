package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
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
public class RecordPaymentRequestDto {
    @NotNull(message = "Paid amount is required")
    @DecimalMin(value = "0.01", message = "Paid amount must be greater than 0")
    private BigDecimal paidAmount;

    @NotNull(message = "Payment date is required")
    private LocalDate paymentDate;

    private String paymentMode;  // CASH, CHEQUE, ONLINE, UPI, CARD, BANK_TRANSFER

    private String transactionId;

    private String receiptNumber;

    private String remarks;

    /** Optional: set next due date when paying partial (student payment plan) */
    private LocalDate nextDueDate;
}
