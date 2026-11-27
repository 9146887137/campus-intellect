package com.smartcampus.campusIntellect.controller.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.smartcampus.campusIntellect.controller.InstitutionConfigController;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.model.InstitutionConfig;
import com.smartcampus.campusIntellect.service.InstitutionConfigService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController("institutionConfigController")
public class InstitutionConfigControllerImpl implements InstitutionConfigController{

    private final static String INSIDE_CLASS_METHOD="Inside @class InstitutionConfigControllerImpl @method:{}";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(InstitutionConfigControllerImpl.class);

    @Autowired
    private InstitutionConfigService institutionConfigService;

    @Override
    public ResponseEntity<ResponseDto<InstitutionConfig>> create(
        @Valid @NotNull(message = "Institution config cannot be null") InstitutionConfig institutionConfig,String uniqueId, boolean isDocumentAttached) {
        log.info(INSIDE_CLASS_METHOD,"create");
        InstitutionConfig inaInstitutionConfig=institutionConfigService.create(institutionConfig, uniqueId, isDocumentAttached);
        ResponseDto<InstitutionConfig> responseDto = new ResponseDto<>(inaInstitutionConfig, 200, "InstitutionConfig created successfully");
        return ResponseEntity.ok(responseDto);
    }
    
}
