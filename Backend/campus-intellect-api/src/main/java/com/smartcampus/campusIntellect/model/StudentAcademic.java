package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import com.smartcampus.campusIntellect.enums.AcademicStatus;
import com.smartcampus.campusIntellect.enums.PromotionStatus;
import com.smartcampus.campusIntellect.enums.Semester;
import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Student Academic Record Entity
 * This is the CORE entity for academic lifecycle automation
 * One student can have multiple academic records (one per year)
 * NEVER update existing records - always create new ones for each year
 */
@Entity
@Table(name = "STUDENT_ACADEMIC", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"STUDENT_FK", "ACADEMIC_YEAR_FK", "YEAR_OF_STUDY"}))
@Data
@EqualsAndHashCode(callSuper = false)
public class StudentAcademic extends Base {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotNull(message = "Student is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    @JsonIgnore
    private Student student;
    
    @NotNull(message = "Department is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DEPARTMENT_FK", nullable = false)
    @JsonIgnore
    private Department department;
    
    @NotNull(message = "Academic year is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ACADEMIC_YEAR_FK", nullable = false)
    @JsonIgnore
    private AcademicYear academicYear;
    
    @NotNull(message = "Year of study is required")
    @Column(name = "YEAR_OF_STUDY", nullable = false)
    private Integer yearOfStudy; // 1, 2, 3, 4, etc.
    
    @Enumerated(EnumType.STRING)
    @Column(name = "CURRENT_SEMESTER")
    private Semester currentSemester = Semester.SEMESTER_1;
    
    @Enumerated(EnumType.STRING)
    @NotNull(message = "Academic status is required")
    @Column(name = "STATUS", nullable = false)
    private AcademicStatus status = AcademicStatus.ENROLLED;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "PROMOTION_STATUS")
    private PromotionStatus promotionStatus = PromotionStatus.PENDING;
    
    // Academic Performance Metrics
    @Column(name = "CGPA")
    private Double cgpa = 0.0;
    
    @Column(name = "SGPA_SEM1")
    private Double sgpaSem1 = 0.0;
    
    @Column(name = "SGPA_SEM2")
    private Double sgpaSem2 = 0.0;
    
    @Column(name = "ATTENDANCE_PERCENTAGE")
    private Double attendancePercentage = 0.0;
    
    @Column(name = "TOTAL_CREDITS")
    private Integer totalCredits = 0;
    
    @Column(name = "EARNED_CREDITS")
    private Integer earnedCredits = 0;
    
    // Behavioral Tracking
    @Column(name = "TOTAL_ABSENCES")
    private Integer totalAbsences = 0;
    
    @Column(name = "DISCIPLINARY_ACTIONS")
    private Integer disciplinaryActions = 0;
    
    @Column(name = "REMARKS", length = 1000)
    private String remarks;
    
    // Result Status
    @Column(name = "IS_PROMOTED")
    private Boolean isPromoted = false;
    
    @Column(name = "IS_DETAINED")
    private Boolean isDetained = false; // Student needs to repeat the year
    
    @Column(name = "IS_GRADUATED")
    private Boolean isGraduated = false;
    
    // References to previous/next academic record
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PREVIOUS_ACADEMIC_FK")
    @JsonIgnore
    private StudentAcademic previousAcademic; // Link to previous year's record
    
    @OneToOne(mappedBy = "previousAcademic", fetch = FetchType.LAZY)
    @JsonIgnore
    private StudentAcademic nextAcademic; // Link to next year's record
    
    // Promotion/Demotion tracking
    @Column(name = "PROMOTION_ELIGIBLE")
    private Boolean promotionEligible = true;
    
    @Column(name = "PROMOTION_REMARKS", length = 500)
    private String promotionRemarks;
    
    @Column(name = "BACKLOG_COUNT")
    private Integer backlogCount = 0; // Number of failed subjects
}
