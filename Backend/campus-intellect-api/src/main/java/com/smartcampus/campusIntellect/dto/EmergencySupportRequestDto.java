package com.smartcampus.campusIntellect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencySupportRequestDto {
    private String title;
    private String description;
    private String emergencyType;       // MEDICAL, SAFETY, TRANSPORT, OTHER
    private String category;            // RISK, ISSUE, SUPPORT_NEEDED
    private String priority;            // CRITICAL, HIGH, MEDIUM, LOW
    private String status;              // OPEN, IN_PROGRESS, RESOLVED, CLOSED
    private Double latitude;
    private Double longitude;
    private String locationAddress;
    private String commentText;
    private LocalDate dueDate;
    // institutionId and studentId are derived from logged-in user
}
