package com.smartcampus.campusIntellect.dto;

import java.time.LocalDate;

import lombok.Data;

@Data
public class InstitutionConfigNotificationWrapper {

    private String institutionName;
    private String title;
    private String description;
    private LocalDate validFrom;
    private LocalDate validTill;
    private String templatePath;
    private String configType;
    private String email;
    private String subject;
    
}
