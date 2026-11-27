package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.AdmissionDashboardController;
import com.smartcampus.campusIntellect.dto.AdmissionDashboardDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.AdmissionDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController("admissionDashboardController")
public class AdmissionDashboardControllerImpl implements AdmissionDashboardController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AdmissionDashboardControllerImpl.class);

    @Autowired
    private AdmissionDashboardService admissionDashboardService;

    @Override
    public ResponseEntity<ResponseDto<AdmissionDashboardDto>> getAdmissionDashboard(
            @PathVariable("institutionId") Long institutionId) {
        log.info("Inside @class AdmissionDashboardControllerImpl @method: getAdmissionDashboard with institutionId: {}", institutionId);
        AdmissionDashboardDto response = admissionDashboardService.getAdmissionDashboard(institutionId);
        return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), 
                "Admission dashboard data retrieved successfully"));
    }
}
