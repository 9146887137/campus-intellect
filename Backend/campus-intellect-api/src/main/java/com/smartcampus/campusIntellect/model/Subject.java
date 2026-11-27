package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;

import com.smartcampus.campusIntellect.enums.AcademicType;

@Entity
@Table(name = "SUBJECT")
@Data
@EqualsAndHashCode(callSuper = false)
public class Subject extends Base{
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotBlank(message = "Unique ID is required")
    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CLASS_FK", nullable = false)
    @NotNull(message = "Class is required")
    private ClassInfo classInfo;
    
    @NotBlank(message = "Subject name is required")
    @Column(name = "SUBJECT_NAME", nullable = false)
    private String subjectName;
    
    @NotBlank(message = "Subject code is required")
    @Column(name = "SUBJECT_CODE", unique = true, nullable = false)
    private String subjectCode;
    
    @Column(name = "DESCRIPTION")
    private String description;

    @Column(name = "CREDITS")
    private Integer credits;

    @Column(name = "MAX_MARKS")
    private Integer maxMarks;
    
    @NotNull(message = "Academic type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "ACADEMIC_TYPE", nullable = false)
    private AcademicType academicType;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SUBJECT_TEACHER_FK")
    private Teacher subjectTeacher;
    
    @OneToMany(mappedBy = "subject", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<StudentMarks> studentMarks;
} 