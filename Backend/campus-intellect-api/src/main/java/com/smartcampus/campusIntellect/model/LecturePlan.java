package com.smartcampus.campusIntellect.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.smartcampus.campusIntellect.enums.LecturePublishStatus;
import com.smartcampus.campusIntellect.enums.TeacherLectureResponseStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "LECTURE_PLAN")
@Data
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
public class LecturePlan extends Base {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotBlank
    @Column(name = "TITLE", nullable = false, length = 500)
    private String title;

    @Column(name = "DESCRIPTION", length = 4000)
    private String description;

    /** Syllabus unit / standard reference (chapter, outcome, etc.) */
    @Column(name = "SYLLABUS_UNIT", length = 1000)
    private String syllabusUnit;

    @NotNull
    @Column(name = "LECTURE_DATE", nullable = false)
    private LocalDate lectureDate;

    @NotNull
    @Column(name = "START_TIME", nullable = false)
    private LocalTime startTime;

    @Column(name = "END_TIME")
    private LocalTime endTime;

    @NotBlank
    @Column(name = "LOCATION", nullable = false, length = 255)
    private String location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    @NotNull
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CLASS_FK", nullable = false)
    @NotNull
    private ClassInfo classInfo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SUBJECT_FK", nullable = false)
    @NotNull
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ASSIGNED_TEACHER_FK", nullable = false)
    @NotNull
    private Teacher assignedTeacher;

    @Enumerated(EnumType.STRING)
    @Column(name = "PUBLISH_STATUS", nullable = false, length = 32)
    private LecturePublishStatus publishStatus = LecturePublishStatus.PUBLISHED;

    @Enumerated(EnumType.STRING)
    @Column(name = "TEACHER_RESPONSE", nullable = false, length = 32)
    private TeacherLectureResponseStatus teacherResponse = TeacherLectureResponseStatus.PENDING;

    @Column(name = "TEACHER_QUERY", length = 2000)
    private String teacherQuery;

    @Column(name = "RESPONDED_AT")
    private LocalDateTime respondedAt;

    @OneToMany(mappedBy = "lecturePlan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("sortOrder ASC, id ASC")
    private List<LectureSubtask> subtasks = new ArrayList<>();
}
