package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Academic Year Entity
 * Represents an academic year configuration (e.g., 2023-2024)
 * Used to manage year-based academic records
 */
@Entity
@Table(name = "ACADEMIC_YEAR")
@Data
@EqualsAndHashCode(callSuper = false)
public class AcademicYear extends Base {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotBlank(message = "Unique ID is required")
    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    @NotNull(message = "Institution is required")
    @JsonIgnore
    private Institution institution;
    
    @NotBlank(message = "Year label is required")
    @Column(name = "YEAR_LABEL", nullable = false)
    private String yearLabel; // e.g., "2023-2024"
    
    @NotNull(message = "Start date is required")
    @Column(name = "START_DATE", nullable = false)
    private LocalDate startDate;
    
    @NotNull(message = "End date is required")
    @Column(name = "END_DATE", nullable = false)
    private LocalDate endDate;
    
    @Column(name = "IS_ACTIVE")
    private Boolean isActive = false; // Only one academic year should be active at a time
    
    @Column(name = "IS_CURRENT")
    private Boolean isCurrent = false; // Current ongoing academic year
    
    @Column(name = "DESCRIPTION")
    private String description;
    
    @Column(name = "MIN_PASSING_CGPA")
    private Double minPassingCgpa = 5.0; // Minimum CGPA required for promotion
    
    @Column(name = "MIN_ATTENDANCE_PERCENTAGE")
    private Double minAttendancePercentage = 75.0; // Minimum attendance for promotion
    
    @Column(name = "PROMOTION_COMPLETED")
    private Boolean promotionCompleted = false; // Flag to track if promotion is done for this year
    
    @Column(name = "PROMOTION_DATE")
    private LocalDate promotionDate; // Date when promotion was executed
}
