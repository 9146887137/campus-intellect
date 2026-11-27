package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.dto.NotificationResponseDto;
import com.smartcampus.campusIntellect.dto.OverdueFeeNotificationRequestDto;
import com.smartcampus.campusIntellect.model.Notification;

import java.util.List;

public interface NotificationService {
    NotificationResponseDto create(NotificationRequestDto request);
    NotificationResponseDto markAsRead(Long id);
    List<NotificationResponseDto> getAllByUserId(Long userId);
    List<NotificationResponseDto> getUnreadByUserId(Long userId);
    List<NotificationResponseDto> getAllByInstitutionIdAndType(Long institutionId, Notification.NotificationType type);
    Long getUnreadCount(Long userId);
    void delete(Long id);

    NotificationResponseDto notifyStudentOverdueFee(OverdueFeeNotificationRequestDto request);
}
