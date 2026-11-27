package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.model.Notification;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NotificationResponseDto {
    private Long id;
    private String title;
    private String message;
    private Notification.NotificationType type;
    private Notification.NotificationStatus status;
    private Long institutionId;
    private String institutionName;
    private Long userId;
    private String userName;
    private LocalDateTime readAt;
    private String actionUrl;
    private LocalDateTime createdTime;
}
