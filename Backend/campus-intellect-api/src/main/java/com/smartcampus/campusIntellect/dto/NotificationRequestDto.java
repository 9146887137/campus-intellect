package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.model.Notification;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NotificationRequestDto {
    @NotBlank(message = "Title is required")
    private String title;
    
    private String message;
    
    @NotNull(message = "Type is required")
    private Notification.NotificationType type;
    
    private Long institutionId;
    private Long userId;
    private String actionUrl;
}
