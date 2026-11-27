package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.dto.CreateFeeRequestDto;
import com.smartcampus.campusIntellect.dto.CreateFeeResponseDto;
import com.smartcampus.campusIntellect.dto.PaymentOrderResponseDto;
import com.smartcampus.campusIntellect.dto.PaymentVerifyRequestDto;
import com.smartcampus.campusIntellect.dto.RecordPaymentRequestDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentFeeItemDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/student-fees")
public interface StudentFeesController {

    @PostMapping("/create-bulk")
    ResponseEntity<ResponseDto<CreateFeeResponseDto>> createFeeForDeptAndClass(
            @Valid @RequestBody @NotNull CreateFeeRequestDto request);

    @GetMapping("/me")
    ResponseEntity<ResponseDto<List<StudentFeeItemDto>>> getMyFees();

    @GetMapping("/institution/{institutionId}/payable")
    ResponseEntity<ResponseDto<List<StudentFeeItemDto>>> getPayableFees(
            @PathVariable("institutionId") @NotNull Long institutionId);

    @PostMapping("/{feeId}/record-payment")
    ResponseEntity<ResponseDto<StudentFeeItemDto>> recordPayment(
            @PathVariable("feeId") @NotNull Long feeId,
            @Valid @RequestBody @NotNull RecordPaymentRequestDto request);

    /** Step 1 – student initiates UPI payment: backend creates a Razorpay order */
    @PostMapping("/{feeId}/create-payment-order")
    ResponseEntity<ResponseDto<PaymentOrderResponseDto>> createPaymentOrder(
            @PathVariable("feeId") @NotNull Long feeId);

    /** Step 2 – frontend confirms payment: backend verifies signature and records payment */
    @PostMapping("/{feeId}/verify-payment")
    ResponseEntity<ResponseDto<StudentFeeItemDto>> verifyAndRecordPayment(
            @PathVariable("feeId") @NotNull Long feeId,
            @Valid @RequestBody @NotNull PaymentVerifyRequestDto request);
}
