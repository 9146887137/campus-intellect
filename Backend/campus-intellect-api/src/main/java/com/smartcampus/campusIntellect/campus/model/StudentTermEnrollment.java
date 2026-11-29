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
 * One student, in one term.
 *
 * <p>A student record says somebody belongs to the institution; this says which term they are
 * actually in, and it is what course registrations, attendance and results hang off. Enrolment
 * writes the first one, and every later term is another row rather than an edit of this one.
 *
 * <p>Only the columns this product writes are mapped. The rest - the grade point averages, the
 * promotion decision, the backlog count - are written by the parts of the schema that own
 * them, and a mapping here would let this service overwrite them with its defaults.
 */
@Entity(name = "CampusStudentTermEnrollment")
@Table(name = "STUDENT_TERM_ENROLLMENT")
@Getter
@Setter
public class StudentTermEnrollment extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    @Column(name = "STUDENT_ID", nullable = false)
    private Long studentId;

    @Column(name = "ACADEMIC_YEAR_ID", nullable = false)
    private Long academicYearId;

    @Column(name = "TERM_ID", nullable = false)
    private Long termId;

    @Column(name = "PROGRAM_ID", nullable = false)
    private Long programId;

    @Column(name = "YEAR_OF_STUDY", nullable = false)
    private Integer yearOfStudy = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "ENROLLMENT_TYPE", nullable = false, length = 20)
    private EnrollmentType enrollmentType = EnrollmentType.REGULAR;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private EnrollmentStatus status = EnrollmentStatus.ENROLLED;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
