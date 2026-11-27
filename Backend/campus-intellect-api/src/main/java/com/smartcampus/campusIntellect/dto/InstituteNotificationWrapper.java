package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class InstituteNotificationWrapper {

    private String instituteName;
    private String instituteCode;
    private String address;
    private Long contact;
    private String instituteEmail;
    private Long contactNumber;
    private String principalemail;
    private String templatePath;
    private String mailSubject;
    
}
