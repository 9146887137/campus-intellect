package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Entity
@Table(name = "EMERGENCY_SUPPORT")
@Data
public class EmergencySupport extends Base {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotBlank
    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    private Institution institution;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    private Student student;

    @NotBlank
    @Column(name = "TITLE", nullable = false, length = 255)
    private String title;

    @Column(name = "DESCRIPTION", length = 2000)
    private String description;

    @NotBlank
    @Column(name = "EMERGENCY_TYPE", nullable = false, length = 50)
    private String emergencyType;

    @NotBlank
    @Column(name = "CATEGORY", nullable = false, length = 50)
    private String category = "SUPPORT_NEEDED";

    @NotBlank
    @Column(name = "PRIORITY", nullable = false, length = 20)
    private String priority = "HIGH";

    @NotBlank
    @Column(name = "STATUS", nullable = false, length = 20)
    private String status = "OPEN";

    @Column(name = "LATITUDE")
    private Double latitude;

    @Column(name = "LONGITUDE")
    private Double longitude;

    @Column(name = "LOCATION_ADDRESS", length = 500)
    private String locationAddress;

    @Column(name = "MAP_LINK", length = 1000)
    private String mapLink;

    @Column(name = "COMMENT_TEXT", length = 2000)
    private String commentText;

    @Column(name = "DUE_DATE")
    private LocalDate dueDate;

    public enum EmergencyType {
        MEDICAL, SAFETY, TRANSPORT, OTHER
    }

    public enum Category {
        RISK, ISSUE, SUPPORT_NEEDED
    }

    public enum Priority {
        CRITICAL, HIGH, MEDIUM, LOW
    }

    public enum Status {
        OPEN, IN_PROGRESS, RESOLVED, CLOSED, WITHDRAWN
    }
}
