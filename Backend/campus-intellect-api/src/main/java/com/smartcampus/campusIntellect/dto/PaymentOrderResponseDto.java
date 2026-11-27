package com.smartcampus.campusIntellect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentOrderResponseDto {

    /** Razorpay order ID to pass to the frontend checkout */
    private String razorpayOrderId;

    /** Amount in paise (multiply INR by 100) */
    private Long amountInPaise;

    /** Always "INR" */
    private String currency;

    /** Public Razorpay key ID (safe to send to frontend) */
    private String keyId;

    /** Fee record ID */
    private Long feeId;

    /** Human-readable fee name */
    private String feeName;

    /** Student name for display on payment screen */
    private String studentName;

    /** Institution name for display on payment screen */
    private String institutionName;

    /** Institution UPI ID shown as a payment hint */
    private String institutionUpiId;
}
