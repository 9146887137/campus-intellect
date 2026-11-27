package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.EmergencySupportController;
import com.smartcampus.campusIntellect.dto.EmergencySupportRequestDto;
import com.smartcampus.campusIntellect.dto.EmergencySupportResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.EmergencySupportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController("emergencySupportController")
public class EmergencySupportControllerImpl implements EmergencySupportController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EmergencySupportControllerImpl.class);

    @Autowired
    private EmergencySupportService emergencySupportService;

    @Override
    public ResponseEntity<ResponseDto<EmergencySupportResponseDto>> create(
            @Valid @RequestBody @NotNull EmergencySupportRequestDto request) {
        log.info("Creating emergency support request");
        try {
            EmergencySupportResponseDto response = emergencySupportService.create(request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Emergency support request created successfully. HOD and Class Teacher have been notified."));
        } catch (Exception e) {
            log.error("Error creating emergency support: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<EmergencySupportResponseDto>>> getAllByInstitutionId(
            @PathVariable("institutionId") @NotNull Long institutionId,
            @RequestParam(required = false) String category) {
        log.info("Fetching emergency support for institution {} category {}", institutionId, category);
        try {
            List<EmergencySupportResponseDto> response = emergencySupportService.getAllByInstitutionId(institutionId, category);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Success"));
        } catch (Exception e) {
            log.error("Error fetching emergency support: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<EmergencySupportResponseDto>>> getAllByStudentId(
            @PathVariable("studentId") @NotNull Long studentId) {
        try {
            List<EmergencySupportResponseDto> response = emergencySupportService.getAllByStudentId(studentId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Success"));
        } catch (Exception e) {
            log.error("Error fetching emergency support for student: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<EmergencySupportResponseDto>> getById(@PathVariable("id") @NotNull Long id) {
        try {
            EmergencySupportResponseDto response = emergencySupportService.getById(id);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Success"));
        } catch (Exception e) {
            log.error("Error fetching emergency support {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<EmergencySupportResponseDto>> updateStatus(
            @PathVariable("id") @NotNull Long id,
            @RequestParam @NotNull String status) {
        return doUpdateStatus(id, status);
    }

    @Override
    public ResponseEntity<ResponseDto<EmergencySupportResponseDto>> updateStatusPost(
            @PathVariable("id") @NotNull Long id,
            @RequestParam @NotNull String status) {
        return doUpdateStatus(id, status);
    }

    private ResponseEntity<ResponseDto<EmergencySupportResponseDto>> doUpdateStatus(Long id, String status) {
        try {
            EmergencySupportResponseDto response = emergencySupportService.updateStatus(id, status);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Status updated successfully"));
        } catch (Exception e) {
            log.error("Error updating emergency support {} status: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
