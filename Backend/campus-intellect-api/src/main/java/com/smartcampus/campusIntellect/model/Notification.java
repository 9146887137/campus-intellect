package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

@Entity
@Table(name = "NOTIFICATION")
@Data
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Notification extends Base {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotBlank(message = "Title is required")
    @Column(name = "TITLE", nullable = false, length = 255)
    private String title;

    @Column(name = "MESSAGE", columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Type is required")
    @Column(name = "TYPE", nullable = false)
    private NotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS")
    private NotificationStatus status = NotificationStatus.UNREAD;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK")
    @JsonIgnore
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_FK")
    @JsonIgnore
    private User user;

    @Column(name = "READ_AT")
    private LocalDateTime readAt;

    @Column(name = "ACTION_URL")
    private String actionUrl;

    public enum NotificationType {
        STUDENT,
        HOD,
        ADMIN,
        PROFESSOR,
        ALL
    }

    public enum NotificationStatus {
        READ,
        UNREAD
    }
}
