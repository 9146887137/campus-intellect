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
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A change in what a student is, kept rather than overwritten.
 *
 * <p>"Suspended since when, and why" is a question somebody will ask, and the status column on
 * the student cannot answer it. The first row is written at enrolment, from nothing to
 * provisional, so the trail starts where the student does.
 */
@Entity(name = "CampusStudentStatusHistory")
@Table(name = "STUDENT_STATUS_HISTORY")
@Getter
@Setter
public class StudentStatusHistory extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "STUDENT_ID", nullable = false)
    private Long studentId;

    /** What they were. Null for the first row: before this, they were not a student. */
    @Enumerated(EnumType.STRING)
    @Column(name = "FROM_STATUS", length = 20)
    private StudentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "TO_STATUS", nullable = false, length = 20)
    private StudentStatus toStatus;

    @Column(name = "EFFECTIVE_DATE", nullable = false)
    private LocalDate effectiveDate;

    @Column(name = "REASON", length = 500)
    private String reason;

    /** The campus-core user who made the change, from their token. */
    @Column(name = "CHANGED_BY")
    private Long changedBy;
}
