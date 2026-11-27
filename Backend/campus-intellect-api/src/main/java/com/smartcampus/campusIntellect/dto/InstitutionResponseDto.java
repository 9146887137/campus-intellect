package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class InstitutionResponseDto {
    private Long id;
    private String uniqueId;
    private String name;
    private String institutionCode;
    private String type;
    private String address;
    private String city;
    private String state;
    private String country;
    private String pincode;
    private String email;
    private String phoneNumber;
    private String website;
    private String principalName;
    private String principalEmail;
    private String principalPhone;
    private String status;
    private String description;
}
