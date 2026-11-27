package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PaymentModeStatsDto {
    private String paymentMode; // CASH, CHEQUE, ONLINE, UPI, CARD, BANK_TRANSFER
    private Long count;
    private BigDecimal totalAmount;
    private Double percentage;
}
