package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.DocumentVerificationDashboardController;
import com.smartcampus.campusIntellect.dto.DocumentVerificationDashboardDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.DocumentVerificationDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController("documentVerificationDashboardController")
public class DocumentVerificationDashboardControllerImpl implements DocumentVerificationDashboardController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DocumentVerificationDashboardControllerImpl.class);

    @Autowired
    private DocumentVerificationDashboardService documentVerificationDashboardService;

    @Override
    public ResponseEntity<ResponseDto<DocumentVerificationDashboardDto>> getDocumentVerificationDashboard(
            @PathVariable("institutionId") Long institutionId) {
        log.info("Inside @class DocumentVerificationDashboardControllerImpl @method: getDocumentVerificationDashboard with institutionId: {}", institutionId);
        DocumentVerificationDashboardDto response = documentVerificationDashboardService.getDocumentVerificationDashboard(institutionId);
        return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                "Document verification dashboard data retrieved successfully"));
    }
}
