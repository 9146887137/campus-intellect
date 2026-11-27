package com.smartcampus.campusIntellect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencySupportEmailParams {
    private String toEmail;
    private String recipientName;      // HOD or Class Teacher name
    private String recipientRole;      // "Head of Department" or "Class Teacher"
    private String studentName;
    private String studentId;
    private String departmentName;
    private String className;
    private String title;
    private String description;
    private String emergencyType;
    private String priority;
    private String mapLink;
    private String locationAddress;
    private String institutionName;
    private String dashboardLink;
}
