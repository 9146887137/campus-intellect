package com.smartcampus.campusIntellect.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.InstituteUpdateWrapper;
import com.smartcampus.campusIntellect.dto.InstitutionRegistrationRequest;
import com.smartcampus.campusIntellect.dto.InstitutionRegistrationResponse;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.InstitutionListItemDto;
import com.smartcampus.campusIntellect.model.Institution;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/institution")
public interface InstitutionController {
    
    @PostMapping(path = "/create")
    ResponseEntity<ResponseDto<Institution>> createInstitution(
     @RequestBody @Valid @NotNull(message ="institution cannot be null" ) Institution institution);

    @PostMapping(path = "/register")
    ResponseEntity<ResponseDto<InstitutionRegistrationResponse>> registerInstitutionWithSuperAdmin(
     @RequestBody @Valid @NotNull(message ="registration request cannot be null" ) InstitutionRegistrationRequest request);

    @PostMapping(path = "/update")
    ResponseEntity<ResponseDto<Institution>> update(
     @RequestBody @Valid @NotNull(message ="institution cannot be null" ) InstituteUpdateWrapper wrapper);


    @GetMapping(path = "/uniqueId/{uniqueId}")
    ResponseEntity<ResponseDto<Institution>> findByUniqueId(@PathVariable("uniqueId") String uniqueId);

    @GetMapping(path = "/list")
    ResponseEntity<ResponseDto<java.util.List<InstitutionListItemDto>>> listForRegistration();

}
