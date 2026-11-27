package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Entity
@Table(name = "USER_BUSINESS_UNIT")
@Data
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class TeacherBusinessUnit extends Base {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "TEACHER_FK", nullable = false)
    @NotNull(message = "Teacher is required")
    private Teacher teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "TEACHER_GROUP_FK", nullable = false)
    @NotNull(message = "Teacher Group is required")
    @JsonIgnore
    private TeacherGroup teacherGroup;

    @Column(name = "IS_OWNER")
    private Boolean isOwner = false;

    // Email is stored in Teacher entity, but we can access it via teacher.email
    // The Base class already has CREATOR and LAST_MODIFIER fields
}

