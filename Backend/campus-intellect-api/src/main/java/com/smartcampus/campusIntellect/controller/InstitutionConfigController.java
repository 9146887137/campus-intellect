package com.smartcampus.campusIntellect.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.model.InstitutionConfig;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/InstitutionConfig")
public interface InstitutionConfigController {

    @PostMapping(path = "/create")
    public ResponseEntity<ResponseDto<InstitutionConfig>> create(
        @RequestBody @Valid @NotNull(message = "Institution config cannot be null") InstitutionConfig institutionConfig,
        @RequestParam(name = "uniqueId") String uniqueId,
        @RequestParam(name = "isDocumentAttached") boolean isDocumentAttached);
    
}
