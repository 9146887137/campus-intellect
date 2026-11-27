package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class DocumentStatusChartDto {
    private Long verified;
    private Long pending;
    private Long rejected;
    private Long expired;
    
    // Percentage for pie chart
    private Double verifiedPercentage;
    private Double pendingPercentage;
    private Double rejectedPercentage;
    private Double expiredPercentage;
}
