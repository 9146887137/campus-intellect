package com.smartcampus.campusIntellect.model;

import java.time.LocalDate;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Entity
@Table(name = "INSTITUTE_CONFIG")
@Data
@EqualsAndHashCode(callSuper = false)
@ToString(exclude = "institute")
public class InstitutionConfig extends Base {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTE_FK", nullable = false)
    private Institution institute;

    @NotBlank(message = "Configuration type is required")
    @Column(name = "CONFIG_TYPE", nullable = false, length = 100)
    private String configType; 
    // Example values: "ANNUAL_CALENDAR", "HOLIDAY_NOTICE", "EXAM_SCHEDULE", "EVENT_NOTICE"

    @NotBlank(message = "Title is required")
    @Column(name = "TITLE", nullable = false, length = 255)
    private String title;

    @Column(name = "DESCRIPTION")
    private String description;

    @NotBlank(message = "Document path is required")
    @Column(name = "DOCUMENT_PATH", nullable = false, length = 500)
    private String documentPath;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", length = 50)
    private Status status = Status.ACTIVE;

    @NotNull(message = "Valid from date is required")
    @Column(name = "VALID_FROM", nullable = false)
    private LocalDate validFrom;

    @NotNull(message = "Valid till date is required")
    @Column(name = "VALID_TILL", nullable = false)
    private LocalDate validTill;

    public enum Status {
        ACTIVE,
        INACTIVE
    }
}
