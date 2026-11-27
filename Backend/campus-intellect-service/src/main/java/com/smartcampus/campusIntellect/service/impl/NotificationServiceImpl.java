package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.dto.NotificationResponseDto;
import com.smartcampus.campusIntellect.dto.OverdueFeeEmailParams;
import com.smartcampus.campusIntellect.dto.OverdueFeeNotificationRequestDto;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Notification;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.repository.NotificationRepository;
import com.smartcampus.campusIntellect.repository.UserRepository;
import com.smartcampus.campusIntellect.service.NotificationIntegrationService;
import com.smartcampus.campusIntellect.service.NotificationService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(NotificationServiceImpl.class);

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private NotificationIntegrationService notificationIntegrationService;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NotificationResponseDto create(NotificationRequestDto request) {
        log.info("Creating notification: {}", request.getTitle());

        Notification notification = new Notification();
        notification.setTitle(request.getTitle());
        notification.setMessage(request.getMessage());
        notification.setType(request.getType());
        notification.setStatus(Notification.NotificationStatus.UNREAD);

        if (request.getInstitutionId() != null) {
            Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
                .orElse(null);
            if (institution == null) {
                throw new BusinessException("Institution not found with id: " + request.getInstitutionId());
            }
            notification.setInstitution(institution);
        }

        if (request.getUserId() != null) {
            // Use getReference to avoid loading User.roles - prevents "shared references to collection" error
            User userRef = entityManager.getReference(User.class, request.getUserId());
            notification.setUser(userRef);
        }

        notification.setActionUrl(request.getActionUrl());

        Notification saved = notificationRepository.save(notification);
        return mapToResponseDto(saved);
    }

    @Override
    @Transactional
    public NotificationResponseDto markAsRead(Long id) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Notification not found with id: " + id));
        
        notification.setStatus(Notification.NotificationStatus.READ);
        notification.setReadAt(LocalDateTime.now());
        
        Notification updated = notificationRepository.save(notification);
        return mapToResponseDto(updated);
    }

    @Override
    public List<NotificationResponseDto> getAllByUserId(Long userId) {
        List<Notification> notifications = notificationRepository.findAllByUserId(userId);
        return notifications.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<NotificationResponseDto> getUnreadByUserId(Long userId) {
        List<Notification> notifications = notificationRepository.findAllByUserIdAndStatus(userId, Notification.NotificationStatus.UNREAD);
        return notifications.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<NotificationResponseDto> getAllByInstitutionIdAndType(Long institutionId, Notification.NotificationType type) {
        List<Notification> notifications = notificationRepository.findAllByInstitutionIdAndType(institutionId, type);
        return notifications.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public Long getUnreadCount(Long userId) {
        return notificationRepository.countUnreadByUserId(userId);
    }

    @Override
    @Transactional
    public NotificationResponseDto notifyStudentOverdueFee(OverdueFeeNotificationRequestDto request) {
        Student student = studentRepository.findById(request.getStudentId())
                .orElseThrow(() -> new BusinessException("Student not found with id: " + request.getStudentId()));

        if (student.getEmail() == null || student.getEmail().isBlank()) {
            throw new BusinessException("Student " + student.getStudentId() + " has no email address. Cannot send reminder.");
        }

        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
                .orElseThrow(() -> new BusinessException("Institution not found with id: " + request.getInstitutionId()));

        String feeLabel = request.getFeeName() != null && !request.getFeeName().isBlank()
                ? request.getFeeName() : (request.getFeeType() != null ? request.getFeeType() : "Fee");
        String amountStr = request.getDueAmount() != null
                ? String.format("₹%,.0f", request.getDueAmount().doubleValue()) : "N/A";
        String daysStr = request.getDaysOverdue() != null ? request.getDaysOverdue() + " days" : "";

        String title = "Overdue Fee Reminder";
        String message = String.format("Your %s of %s is overdue%s. Please pay at the earliest.",
                feeLabel, amountStr, daysStr.isEmpty() ? "" : " by " + daysStr);

        NotificationResponseDto result;
        User user = userRepository.findByEmail(student.getEmail()).orElse(null);
        if (user == null && student.getUser() != null) {
            user = student.getUser();
        }
        if (user != null) {
            NotificationRequestDto notificationRequest = new NotificationRequestDto();
            notificationRequest.setTitle(title);
            notificationRequest.setMessage(message);
            notificationRequest.setType(Notification.NotificationType.STUDENT);
            notificationRequest.setInstitutionId(institution.getId());
            notificationRequest.setUserId(user.getId());
            notificationRequest.setActionUrl("/accounting/fees");
            result = create(notificationRequest);
            log.info("In-app notification created for student {} (user {})", request.getStudentId(), user.getId());
        } else {
            result = new NotificationResponseDto();
            result.setId(0L);
            result.setTitle(title);
            result.setMessage(message);
            result.setType(Notification.NotificationType.STUDENT);
            log.info("No user account for student {} - sending email only to {}", request.getStudentId(), student.getEmail());
        }

        // Send email reminder (works for all students with email, with or without login)
        {
            try {
                String emailAmountStr = request.getDueAmount() != null
                        ? String.format("₹%,.0f", request.getDueAmount().doubleValue()) : "N/A";
                String dueDateStr = request.getDueDate() != null
                        ? request.getDueDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy")) : "—";
                String emailDaysStr = request.getDaysOverdue() != null ? request.getDaysOverdue() + " days" : "—";

                OverdueFeeEmailParams emailParams = OverdueFeeEmailParams.builder()
                        .toEmail(student.getEmail())
                        .studentName(student.getFirstName() != null ? student.getFirstName() + " " + (student.getLastName() != null ? student.getLastName() : "") : student.getStudentId())
                        .feeType(request.getFeeType() != null ? request.getFeeType() : "Fee")
                        .feeName(request.getFeeName() != null ? request.getFeeName() : "—")
                        .dueAmount(emailAmountStr)
                        .dueDate(dueDateStr)
                        .daysOverdue(emailDaysStr)
                        .institutionName(institution.getName() != null ? institution.getName() : "Campus Intellect")
                        .dashboardLink("https://campusintellect.com/login")
                        .build();
                notificationIntegrationService.sendOverdueFeeReminderEmail(emailParams);
                log.info("Overdue fee reminder email sent to: {}", student.getEmail());
            } catch (Exception e) {
                log.warn("Failed to send overdue fee email to {}: {}", student.getEmail(), e.getMessage());
            }
        }

        return result;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!notificationRepository.existsById(id)) {
            throw new BusinessException("Notification not found with id: " + id);
        }
        notificationRepository.deleteById(id);
    }

    private NotificationResponseDto mapToResponseDto(Notification notification) {
        NotificationResponseDto dto = new NotificationResponseDto();
        dto.setId(notification.getId());
        dto.setTitle(notification.getTitle());
        dto.setMessage(notification.getMessage());
        dto.setType(notification.getType());
        dto.setStatus(notification.getStatus());
        
        if (notification.getInstitution() != null) {
            dto.setInstitutionId(notification.getInstitution().getId());
            dto.setInstitutionName(notification.getInstitution().getName());
        }
        
        if (notification.getUser() != null) {
            Long userId = notification.getUser().getId(); // proxy getId() does not load User.roles
            dto.setUserId(userId);
            dto.setUserName(userRepository.findUsernameById(userId).orElse(null)); // avoid loading User entity
        }
        
        dto.setReadAt(notification.getReadAt());
        dto.setActionUrl(notification.getActionUrl());
        if (notification.getCreatedTime() != null) {
            dto.setCreatedTime(notification.getCreatedTime().toInstant()
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDateTime());
        }
        
        return dto;
    }
}
