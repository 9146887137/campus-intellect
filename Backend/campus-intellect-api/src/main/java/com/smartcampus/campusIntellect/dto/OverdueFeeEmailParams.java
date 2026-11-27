package com.smartcampus.campusIntellect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverdueFeeEmailParams {
    private String toEmail;
    private String studentName;
    private String feeType;
    private String feeName;
    private String dueAmount;
    private String dueDate;
    private String daysOverdue;
    private String institutionName;
    private String dashboardLink;
}
