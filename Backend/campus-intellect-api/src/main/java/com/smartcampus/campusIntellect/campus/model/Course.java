package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A course the department owns - the subject taught, not an instance of it being taught.
 *
 * <p>A course belongs to the department that owns the syllabus, whichever programme borrows it.
 */
@Entity(name = "CampusCourse")
@Table(name = "COURSE")
@Getter
@Setter
public class Course extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    @Column(name = "DEPARTMENT_ID", nullable = false)
    private Long departmentId;

    @Column(name = "CODE", nullable = false, length = 24)
    private String code;

    @Column(name = "TITLE", nullable = false, length = 200)
    private String title;

    @Column(name = "SHORT_TITLE", length = 60)
    private String shortTitle;

    @Enumerated(EnumType.STRING)
    @Column(name = "COURSE_TYPE", nullable = false, length = 20)
    private CourseType courseType;

    @Column(name = "CREDITS", nullable = false, precision = 4, scale = 1)
    private BigDecimal credits;

    @Column(name = "THEORY_HOURS", nullable = false)
    private Integer theoryHours;

    @Column(name = "PRACTICAL_HOURS", nullable = false)
    private Integer practicalHours;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private CourseStatus status = CourseStatus.ACTIVE;

    @Column(name = "DELETED_AT")
    private LocalDateTime deletedAt;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
