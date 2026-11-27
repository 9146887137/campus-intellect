package com.smartcampus.campusIntellect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventPublishedEmailParams {
    private String toEmail;
    private String studentName;
    private String eventTitle;
    private String eventDate;
    private String eventTime;
    private String location;
    private String institutionName;
    private String dashboardLink;
}
