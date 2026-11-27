package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.NotificationController;
import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.dto.NotificationResponseDto;
import com.smartcampus.campusIntellect.dto.OverdueFeeNotificationRequestDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.model.Notification;
import com.smartcampus.campusIntellect.service.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController("notificationController")
public class NotificationControllerImpl implements NotificationController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(NotificationControllerImpl.class);

    @Autowired
    private NotificationService notificationService;

    @Override
    public ResponseEntity<ResponseDto<NotificationResponseDto>> create(
            @Valid @RequestBody @NotNull(message = "Request cannot be null") NotificationRequestDto request) {
        log.info("Inside @class NotificationControllerImpl @method: create");
        try {
            NotificationResponseDto response = notificationService.create(request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Notification created successfully"));
        } catch (Exception e) {
            log.error("Error creating notification: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<NotificationResponseDto>> markAsRead(
            @PathVariable("id") @NotNull(message = "Notification ID is required") Long id) {
        log.info("Inside @class NotificationControllerImpl @method: markAsRead with id: {}", id);
        try {
            NotificationResponseDto response = notificationService.markAsRead(id);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Notification marked as read"));
        } catch (Exception e) {
            log.error("Error marking notification as read with id {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<NotificationResponseDto>>> getAllByUserId(
            @PathVariable("userId") @NotNull(message = "User ID is required") Long userId) {
        log.info("Inside @class NotificationControllerImpl @method: getAllByUserId with userId: {}", userId);
        try {
            List<NotificationResponseDto> response = notificationService.getAllByUserId(userId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Notifications retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving notifications for userId {}: {}", userId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<NotificationResponseDto>>> getUnreadByUserId(
            @PathVariable("userId") @NotNull(message = "User ID is required") Long userId) {
        log.info("Inside @class NotificationControllerImpl @method: getUnreadByUserId with userId: {}", userId);
        try {
            List<NotificationResponseDto> response = notificationService.getUnreadByUserId(userId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Unread notifications retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving unread notifications for userId {}: {}", userId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Long>> getUnreadCount(
            @PathVariable("userId") @NotNull(message = "User ID is required") Long userId) {
        log.info("Inside @class NotificationControllerImpl @method: getUnreadCount with userId: {}", userId);
        try {
            Long count = notificationService.getUnreadCount(userId);
            return ResponseEntity.ok(new ResponseDto<>(count, HttpStatus.OK.value(), "Unread count retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving unread count for userId {}: {}", userId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<NotificationResponseDto>>> getAllByInstitutionIdAndType(
            @PathVariable("institutionId") @NotNull(message = "Institution ID is required") Long institutionId,
            @PathVariable("type") @NotNull(message = "Type is required") Notification.NotificationType type) {
        log.info("Inside @class NotificationControllerImpl @method: getAllByInstitutionIdAndType with institutionId: {} and type: {}", institutionId, type);
        try {
            List<NotificationResponseDto> response = notificationService.getAllByInstitutionIdAndType(institutionId, type);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Notifications retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving notifications for institutionId {} and type {}: {}", institutionId, type, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<NotificationResponseDto>> notifyStudentOverdueFee(
            @Valid @RequestBody @NotNull(message = "Request cannot be null") OverdueFeeNotificationRequestDto request) {
        log.info("Inside @class NotificationControllerImpl @method: notifyStudentOverdueFee for studentId: {}", request.getStudentId());
        try {
            NotificationResponseDto response = notificationService.notifyStudentOverdueFee(request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Notification sent to student successfully"));
        } catch (Exception e) {
            log.error("Error sending overdue fee notification to student {}: {}", request.getStudentId(), e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> delete(
            @PathVariable("id") @NotNull(message = "Notification ID is required") Long id) {
        log.info("Inside @class NotificationControllerImpl @method: delete with id: {}", id);
        try {
            notificationService.delete(id);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Notification deleted successfully"));
        } catch (Exception e) {
            log.error("Error deleting notification with id {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
