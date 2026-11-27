package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.enums.InstitutionStatus;
import com.smartcampus.campusIntellect.enums.InstitutionType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InstitutionRegistrationRequest {
    
    // Institution details
    @NotBlank(message = "Institution name is required")
    private String institutionName;
    
    @NotNull(message = "Institution type is required")
    private InstitutionType institutionType;
    
    @NotBlank(message = "Address is required")
    private String address;
    
    @NotBlank(message = "City is required")
    private String city;
    
    private String division;
    private String region;
    private String postOffice;
    private String state;
    private String country;
    
    @NotBlank(message = "Pincode is required")
    private String pincode;
    
    @Email(message = "Invalid email format")
    @NotBlank(message = "Email is required")
    private String institutionEmail;
    
    @NotBlank(message = "Phone number is required")
    private String phoneNumber;
    
    private String website;
    private String principalName;
    private String principalEmail;
    private String principalPhone;
    private String description;
    
    @NotNull(message = "Institution status is required")
    private InstitutionStatus status;
    
    // Super Admin user details
    @NotBlank(message = "Super admin username is required")
    private String superAdminUsername;
    
    @Email(message = "Invalid email format")
    @NotBlank(message = "Super admin email is required")
    private String superAdminEmail;
    
    @NotBlank(message = "Super admin password is required")
    private String superAdminPassword;
    
    @NotBlank(message = "Super admin first name is required")
    private String superAdminFirstName;
    
    @NotBlank(message = "Super admin last name is required")
    private String superAdminLastName;
}
