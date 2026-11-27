package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.ToString;

import lombok.EqualsAndHashCode;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


@Entity
@Table(name = "DEPARTMENT" , uniqueConstraints = @UniqueConstraint(columnNames = {"INSTITUTION_FK", "NAME"}))
@Data
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
// @NamedQuery(name = "findDepartMentsByInstituteId", query = "SELECT d FROM Department d WHERE d.institution.id = :instituteId")
public class Department extends Base{
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Unique ID is required")
    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    @NotNull(message = "Institution is required")
    @JsonIgnore
    private Institution institution;
    
    @NotBlank(message = "Department name is required")
    @Column(name = "NAME", nullable = false)
    private String name;
    
    @NotBlank(message = "Department code is required")
    @Column(name = "DEPARTMENT_CODE", unique = true, nullable = false)
    private String departmentCode;
    
    @Column(name = "DESCRIPTION", columnDefinition="LONGTEXT")
    private String description;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "HEAD_OF_DEPARTMENT_FK")
    @JsonIgnore
    private Teacher hod;
    
    @OneToMany(mappedBy = "department", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Teacher> teachers;
    
    @OneToMany(mappedBy = "department", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<ClassInfo> classes;
} 