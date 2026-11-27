package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.StudentFeesController;
import com.smartcampus.campusIntellect.dto.CreateFeeRequestDto;
import com.smartcampus.campusIntellect.dto.CreateFeeResponseDto;
import com.smartcampus.campusIntellect.dto.PaymentOrderResponseDto;
import com.smartcampus.campusIntellect.dto.PaymentVerifyRequestDto;
import com.smartcampus.campusIntellect.dto.RecordPaymentRequestDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentFeeItemDto;
import com.smartcampus.campusIntellect.service.StudentFeesService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/student-fees")
public class StudentFeesControllerImpl implements StudentFeesController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StudentFeesControllerImpl.class);

    @Autowired
    private StudentFeesService studentFeesService;

    @Override
    @PostMapping("/create-bulk")
    public ResponseEntity<ResponseDto<CreateFeeResponseDto>> createFeeForDeptAndClass(
            @Valid @RequestBody @NotNull CreateFeeRequestDto request) {
        try {
            CreateFeeResponseDto result = studentFeesService.createFeeForDeptAndClass(request);
            return ResponseEntity.ok(new ResponseDto<>(result, HttpStatus.OK.value(),
                    "Fees created successfully. " + result.getFeesCreated() + " students notified."));
        } catch (Exception e) {
            log.error("Error creating fees: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentFeeItemDto>>> getMyFees() {
        try {
            List<StudentFeeItemDto> list = studentFeesService.getMyFees();
            return ResponseEntity.ok(new ResponseDto<>(list, HttpStatus.OK.value(), "Success"));
        } catch (Exception e) {
            log.error("Error fetching my fees: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentFeeItemDto>>> getPayableFees(
            @PathVariable("institutionId") @NotNull Long institutionId) {
        try {
            List<StudentFeeItemDto> list = studentFeesService.getPayableFees(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(list, HttpStatus.OK.value(), "Success"));
        } catch (Exception e) {
            log.error("Error fetching payable fees: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentFeeItemDto>> recordPayment(
            @PathVariable("feeId") @NotNull Long feeId,
            @Valid @RequestBody @NotNull RecordPaymentRequestDto request) {
        try {
            StudentFeeItemDto result = studentFeesService.recordPayment(feeId, request);
            return ResponseEntity.ok(new ResponseDto<>(result, HttpStatus.OK.value(), "Payment recorded successfully"));
        } catch (Exception e) {
            log.error("Error recording payment: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @PostMapping("/{feeId}/create-payment-order")
    public ResponseEntity<ResponseDto<PaymentOrderResponseDto>> createPaymentOrder(
            @PathVariable("feeId") @NotNull Long feeId) {
        try {
            PaymentOrderResponseDto result = studentFeesService.createPaymentOrder(feeId);
            return ResponseEntity.ok(new ResponseDto<>(result, HttpStatus.OK.value(), "Payment order created"));
        } catch (Exception e) {
            log.error("Error creating payment order for fee {}: {}", feeId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @PostMapping("/{feeId}/verify-payment")
    public ResponseEntity<ResponseDto<StudentFeeItemDto>> verifyAndRecordPayment(
            @PathVariable("feeId") @NotNull Long feeId,
            @Valid @RequestBody @NotNull PaymentVerifyRequestDto request) {
        try {
            StudentFeeItemDto result = studentFeesService.verifyAndRecordPayment(feeId, request);
            return ResponseEntity.ok(new ResponseDto<>(result, HttpStatus.OK.value(), "Payment verified and recorded successfully"));
        } catch (Exception e) {
            log.error("Error verifying payment for fee {}: {}", feeId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
