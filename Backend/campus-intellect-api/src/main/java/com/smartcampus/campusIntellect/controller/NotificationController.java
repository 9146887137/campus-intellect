package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.dto.NotificationResponseDto;
import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.dto.OverdueFeeNotificationRequestDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.model.Notification;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notification")
public interface NotificationController {

    @PostMapping("/create")
    ResponseEntity<ResponseDto<NotificationResponseDto>> create(
            @Valid @RequestBody @NotNull(message = "Request cannot be null") NotificationRequestDto request);

    @PutMapping("/read/{id}")
    ResponseEntity<ResponseDto<NotificationResponseDto>> markAsRead(
            @PathVariable @NotNull(message = "Notification ID is required") Long id);

    @GetMapping("/user/{userId}")
    ResponseEntity<ResponseDto<List<NotificationResponseDto>>> getAllByUserId(
            @PathVariable @NotNull(message = "User ID is required") Long userId);

    @GetMapping("/user/{userId}/unread")
    ResponseEntity<ResponseDto<List<NotificationResponseDto>>> getUnreadByUserId(
            @PathVariable @NotNull(message = "User ID is required") Long userId);

    @GetMapping("/user/{userId}/unread-count")
    ResponseEntity<ResponseDto<Long>> getUnreadCount(
            @PathVariable @NotNull(message = "User ID is required") Long userId);

    @GetMapping("/institution/{institutionId}/type/{type}")
    ResponseEntity<ResponseDto<List<NotificationResponseDto>>> getAllByInstitutionIdAndType(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId,
            @PathVariable @NotNull(message = "Type is required") Notification.NotificationType type);

    @DeleteMapping("/delete/{id}")
    ResponseEntity<ResponseDto<Void>> delete(
            @PathVariable @NotNull(message = "Notification ID is required") Long id);

    @PostMapping("/notify-student-overdue-fee")
    ResponseEntity<ResponseDto<NotificationResponseDto>> notifyStudentOverdueFee(
            @Valid @RequestBody @NotNull(message = "Request cannot be null") OverdueFeeNotificationRequestDto request);
}
