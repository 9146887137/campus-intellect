package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

@Entity
@Table(name = "STUDENT_MARKS")
@Data
@EqualsAndHashCode(callSuper = false)
public class StudentMarks extends Base{
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotBlank(message = "Unique ID is required")
    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    @NotNull(message = "Student is required")
    private Student student;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SUBJECT_FK", nullable = false)
    @NotNull(message = "Subject is required")
    private Subject subject;
    
    @NotNull(message = "Marks obtained is required")
    @DecimalMin(value = "0.0", message = "Marks cannot be negative")
    @DecimalMax(value = "100.0", message = "Marks cannot exceed 100")
    @Column(name = "MARKS_OBTAINED")
    private BigDecimal marksObtained;
    
    @NotNull(message = "Total marks is required")
    @DecimalMin(value = "0.0", message = "Total marks cannot be negative")
    @Column(name = "TOTAL_MARKS")
    private BigDecimal totalMarks;
    
    @NotBlank(message = "Exam type is required")
    @Column(name = "EXAM_TYPE")
    public String examType; 
    
    @NotNull(message = "Academic year is required")
    @Column(name = "ACADEMIC_YEAR")
    private Integer academicYear;
    
    @Column(name = "REMARKS")
    private String remarks;
} 