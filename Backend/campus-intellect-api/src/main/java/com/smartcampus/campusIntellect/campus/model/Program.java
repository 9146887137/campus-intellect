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
 * A programme of study a department runs - a degree, a diploma, a school standard.
 *
 * <p>Students belong to a programme, and a programme belongs to a department. That is the chain a
 * department's student count is counted along.
 */
@Entity(name = "CampusProgram")
@Table(name = "PROGRAM")
@Getter
@Setter
public class Program extends Base {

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

    @Column(name = "CODE", nullable = false, length = 20)
    private String code;

    @Column(name = "NAME", nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "LEVEL", nullable = false, length = 20)
    private ProgramLevel level;

    @Enumerated(EnumType.STRING)
    @Column(name = "ACADEMIC_PATTERN", nullable = false, length = 20)
    private AcademicPattern academicPattern;

    @Column(name = "DURATION_YEARS", nullable = false, precision = 3, scale = 1)
    private BigDecimal durationYears;

    @Column(name = "TERMS_PER_YEAR", nullable = false)
    private Integer termsPerYear;

    @Column(name = "TOTAL_CREDITS")
    private Integer totalCredits;

    /** How many students it may take in a year. Null when uncapped. */
    @Column(name = "INTAKE_CAPACITY")
    private Integer intakeCapacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private ProgramStatus status = ProgramStatus.ACTIVE;

    @Column(name = "DELETED_AT")
    private LocalDateTime deletedAt;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
