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

/**
 * The students who started a programme together.
 *
 * <p>A batch is the year group: "B.Tech CSE 2026", "Class X 2025-26", "November electrician
 * intake". It is what a class list is a list of, what a roll number is numbered within, and
 * what an offer puts somebody into - so a student cannot exist without one.
 *
 * <p>Separate from the programme because a programme runs for years and takes a new group each
 * time. Separate from the academic year because a four-year batch spans four of them; the year
 * here is the one they were admitted in, which is what names the batch.
 */
@Entity(name = "CampusBatch")
@Table(name = "BATCH")
@Getter
@Setter
public class Batch extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    @Column(name = "PROGRAM_ID", nullable = false)
    private Long programId;

    /** The academic year they were admitted in, which is what the batch is named after. */
    @Column(name = "ADMISSION_YEAR_ID", nullable = false)
    private Long admissionYearId;

    @Column(name = "CODE", nullable = false, length = 30)
    private String code;

    @Column(name = "NAME", nullable = false, length = 120)
    private String name;

    /** The year they are expected to finish, where the institution records it. */
    @Column(name = "EXPECTED_GRADUATION_YEAR")
    private Integer expectedGraduationYear;

    /** How many places the group has. */
    @Column(name = "INTAKE_CAPACITY", nullable = false)
    private Integer intakeCapacity = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private BatchStatus status = BatchStatus.ACTIVE;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
