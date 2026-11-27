package com.smartcampus.campusIntellect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencySupportResponseDto {
    private Long id;
    private String uniqueId;
    private Long institutionId;
    private String institutionName;
    private Long studentId;
    private String studentName;
    private String studentIdCode;
    private String title;
    private String description;
    private String emergencyType;
    private String category;
    private String priority;
    private String status;
    private Double latitude;
    private Double longitude;
    private Double institutionLatitude;
    private Double institutionLongitude;
    private String locationAddress;
    private String mapLink;
    private String commentText;
    private LocalDate dueDate;
    private LocalDateTime createdTime;
    private Integer attachmentCount;
    private Integer commentCount;
    private Boolean isOwner;
}
