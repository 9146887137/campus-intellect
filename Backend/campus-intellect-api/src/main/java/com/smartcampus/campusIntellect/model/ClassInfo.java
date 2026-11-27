package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

import com.smartcampus.campusIntellect.enums.ClassType;

@Entity
@Table(name = "CLASS_INFO")
@Data
@EqualsAndHashCode(callSuper = false)
public class ClassInfo extends Base{
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Unique ID is required")
    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    @NotNull(message = "Institution is required")
    private Institution institution;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DEPARTMENT_FK")
    private Department department;
    
    @NotBlank(message = "Class name is required")
    @Column(name = "CLASS_NAME", nullable = false)
    private String className;
    
    @NotNull(message = "Academic year is required")
    @Column(name = "ACADEMIC_YEAR")
    private Integer academicYear;
    
    @NotBlank(message = "Section is required")
    @Column(name = "SECTION")
    private String section;
    
    @NotNull(message = "Class type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "CLASS_TYPE")
    private ClassType classType;

    @Column(name = "DESCRIPTION")
    private String description;

    @Column(name = "MAX_STUDENTS")
    private Integer maxStudents;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CLASS_TEACHER_FK")
    private Teacher classTeacher;
    
    @OneToMany(mappedBy = "classInfo", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Student> students;
    
    @OneToMany(mappedBy = "classInfo", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Subject> subjects;

}