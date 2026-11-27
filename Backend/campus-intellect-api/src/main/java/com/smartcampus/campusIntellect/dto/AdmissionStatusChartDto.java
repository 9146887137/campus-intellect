package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class AdmissionStatusChartDto {
    private Long pending;
    private Long inProgress;
    private Long completed;
    private Long rejected;
    
    // Percentage for pie chart
    private Double pendingPercentage;
    private Double inProgressPercentage;
    private Double completedPercentage;
    private Double rejectedPercentage;
}
