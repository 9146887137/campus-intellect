package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.CreateFeeRequestDto;
import com.smartcampus.campusIntellect.dto.CreateFeeResponseDto;
import com.smartcampus.campusIntellect.dto.PaymentOrderResponseDto;
import com.smartcampus.campusIntellect.dto.PaymentVerifyRequestDto;
import com.smartcampus.campusIntellect.dto.RecordPaymentRequestDto;
import com.smartcampus.campusIntellect.dto.StudentFeeItemDto;

import java.util.List;

public interface StudentFeesService {

    List<StudentFeeItemDto> getMyFees();

    List<StudentFeeItemDto> getPayableFees(Long institutionId);

    StudentFeeItemDto recordPayment(Long feeId, RecordPaymentRequestDto request);

    CreateFeeResponseDto createFeeForDeptAndClass(CreateFeeRequestDto request);

    /** Creates a Razorpay order for the given fee; uses institution-level keys or falls back to app config */
    PaymentOrderResponseDto createPaymentOrder(Long feeId);

    /** Verifies Razorpay signature and, on success, auto-records the payment */
    StudentFeeItemDto verifyAndRecordPayment(Long feeId, PaymentVerifyRequestDto request);
}
