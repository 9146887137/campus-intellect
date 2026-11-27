package com.smartcampus.campusIntellect.controller.impl;

import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import com.smartcampus.campusIntellect.controller.InstitutionController;
import com.smartcampus.campusIntellect.dto.InstituteUpdateWrapper;
import com.smartcampus.campusIntellect.dto.InstitutionRegistrationRequest;
import com.smartcampus.campusIntellect.dto.InstitutionRegistrationResponse;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.InstitutionListItemDto;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.security.AuthenticationService;
import com.smartcampus.campusIntellect.service.InstitutionService;
import com.smartcampus.campusIntellect.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController("institutionController")
public class InstitutionControllerImpl implements InstitutionController {

    @Autowired
    private InstitutionService institutionService;

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private UserService userService;

    @Override
    public ResponseEntity<ResponseDto<Institution>> createInstitution(
            @Valid @NotNull(message = "institution cannot be null") Institution institution) {
        Institution dbInstitution=institutionService.create(institution);
        ResponseDto<Institution> responseDto = new ResponseDto<>(dbInstitution, 200, "Institution created successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<Institution>> update(@Valid @NotNull(message = "institution cannot be null") InstituteUpdateWrapper wrapper) {
        Institution institution=institutionService.update(wrapper);
        ResponseDto<Institution> responseDto = new ResponseDto<>(institution, 200, "Institution updated successfully");
        return ResponseEntity.ok(responseDto);
    }


    @Override
    public ResponseEntity<ResponseDto<Institution>> findByUniqueId(@PathVariable("uniqueId") String uniqueId) {
        Institution institution = institutionService.findByUniqueId(uniqueId);
        ResponseDto<Institution> responseDto = new ResponseDto<>(institution, 200, "Institution fetched successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<java.util.List<InstitutionListItemDto>>> listForRegistration() {
        java.util.List<InstitutionListItemDto> list = institutionService.listForRegistration();
        return ResponseEntity.ok(new ResponseDto<>(list, 200, "Success"));
    }

    @Override
    public ResponseEntity<ResponseDto<InstitutionRegistrationResponse>> registerInstitutionWithSuperAdmin(
            @Valid @NotNull(message = "registration request cannot be null") InstitutionRegistrationRequest request) {
        try {
            InstitutionRegistrationResponse response = performRegistration(request);
            ResponseDto<InstitutionRegistrationResponse> responseDto = new ResponseDto<>(
                response, HttpStatus.OK.value(), "Institution and Super Admin registered successfully");
            return ResponseEntity.ok(responseDto);
        } catch (BusinessException e) {
            ResponseDto<InstitutionRegistrationResponse> errorResponse = new ResponseDto<>(
                null, HttpStatus.BAD_REQUEST.value(), "Registration failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(InstitutionControllerImpl.class);
            log.error("Error during institution registration: ", e);
            ResponseDto<InstitutionRegistrationResponse> errorResponse = new ResponseDto<>(
                null, HttpStatus.INTERNAL_SERVER_ERROR.value(), "Registration failed: " + (e.getMessage() != null ? e.getMessage() : "Unknown error occurred"));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    private InstitutionRegistrationResponse performRegistration(InstitutionRegistrationRequest request) {
        // Check if username or email already exists
        if (userService.existsByUsername(request.getSuperAdminUsername())) {
            throw new BusinessException("Username already exists: " + request.getSuperAdminUsername());
        }
        if (userService.existsByEmail(request.getSuperAdminEmail())) {
            throw new BusinessException("Email already exists: " + request.getSuperAdminEmail());
        }

        // Create Institution
        Institution institution = new Institution();
        institution.setName(request.getInstitutionName());
        institution.setType(request.getInstitutionType());
        institution.setAddress(request.getAddress());
        // Ensure city is not null for validation
        institution.setCity(request.getCity() != null && !request.getCity().trim().isEmpty() ? request.getCity() : "Unknown");
        institution.setDivision(request.getDivision());
        institution.setRegion(request.getRegion());
        institution.setPostOffice(request.getPostOffice());
        institution.setState(request.getState());
        institution.setCountry(request.getCountry());
        // Ensure pincode is not null for validation
        institution.setPincode(request.getPincode() != null && !request.getPincode().trim().isEmpty() ? request.getPincode() : "000000");
        institution.setEmail(request.getInstitutionEmail());
        institution.setPhoneNumber(request.getPhoneNumber());
        institution.setWebsite(request.getWebsite());
        institution.setPrincipalName(request.getPrincipalName());
        institution.setPrincipalEmail(request.getPrincipalEmail());
        institution.setPrincipalPhone(request.getPrincipalPhone());
        institution.setDescription(request.getDescription());
        institution.setStatus(request.getStatus());

        Institution savedInstitution = institutionService.create(institution);

        // Create Super Admin User
        User superAdmin = new User();
        superAdmin.setUsername(request.getSuperAdminUsername());
        superAdmin.setEmail(request.getSuperAdminEmail());
        superAdmin.setPassword(request.getSuperAdminPassword());
        superAdmin.setFirstName(request.getSuperAdminFirstName());
        superAdmin.setLastName(request.getSuperAdminLastName());
        superAdmin.setInstitution(savedInstitution);
        
        Set<User.Role> roles = new HashSet<>();
        roles.add(User.Role.SUPER_ADMIN);
        superAdmin.setRoles(roles);
        superAdmin.setIsActive(true);

        User savedSuperAdmin = authenticationService.register(superAdmin);

        // Create response
        InstitutionRegistrationResponse response = new InstitutionRegistrationResponse();
        response.setInstitution(savedInstitution);
        response.setSuperAdmin(savedSuperAdmin);
        response.setMessage("Institution and Super Admin registered successfully");
        
        return response;
    }
}
