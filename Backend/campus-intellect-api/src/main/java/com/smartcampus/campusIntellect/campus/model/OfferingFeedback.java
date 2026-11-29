package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * What one student thought of the teaching on one offering.
 *
 * <p>Attached to the offering and the teacher together, not to the teacher alone: an offering
 * can have a co-teacher and a lab instructor, and a judgement belongs to the person it was
 * about. A teacher's own figure is the average over their offerings, worked out when it is
 * read rather than stored, so it cannot drift from the rows behind it.
 *
 * <p>{@code studentId} is held so that one student cannot rate the same teaching twice. It is
 * never returned beside the scores: feedback leaves this service as counts and averages.
 */
@Entity(name = "CampusOfferingFeedback")
@Table(name = "OFFERING_FEEDBACK")
@Getter
@Setter
public class OfferingFeedback extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", nullable = false, length = 26, updatable = false)
    private String publicId;

    @Column(name = "INSTITUTION_ID", nullable = false)
    private Long institutionId;

    /** COURSE_OFFERING.ID the feedback is about. */
    @Column(name = "OFFERING_ID", nullable = false)
    private Long offeringId;

    /** STAFF.ID of the person who taught it. */
    @Column(name = "STAFF_ID", nullable = false)
    private Long staffId;

    /** STUDENT.ID of whoever gave it. Never returned with the scores. */
    @Column(name = "STUDENT_ID", nullable = false)
    private Long studentId;

    @Column(name = "TEACHING_SCORE", nullable = false)
    private Integer teachingScore;

    @Column(name = "CLARITY_SCORE", nullable = false)
    private Integer clarityScore;

    @Column(name = "ENGAGEMENT_SCORE", nullable = false)
    private Integer engagementScore;

    @Column(name = "FAIRNESS_SCORE", nullable = false)
    private Integer fairnessScore;

    @Column(name = "AVAILABILITY_SCORE", nullable = false)
    private Integer availabilityScore;

    /**
     * The average of the five.
     *
     * <p>Stored so a list of teachers can be ordered by it without recomputing five columns per
     * row. Written by the service, never by the caller.
     */
    @Column(name = "OVERALL_SCORE", nullable = false, precision = 3, scale = 2)
    private BigDecimal overallScore;

    @Column(name = "COMMENTS", length = 1000)
    private String comments;

    @Column(name = "SUBMITTED_AT", nullable = false)
    private LocalDateTime submittedAt;

    @Version
    @Column(name = "ROW_VERSION", nullable = false)
    private Long rowVersion;
}
