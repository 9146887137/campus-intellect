package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.smartcampus.campusIntellect.enums.MeetingEventStatus;

@Entity
@Table(name = "MEETING_EVENT")
@Data
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class MeetingEvent extends Base {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotBlank(message = "Title is required")
    @Column(name = "TITLE", nullable = false, length = 255)
    private String title;

    @Column(name = "DESCRIPTION", length = 2000)
    private String description;

    @NotNull(message = "Event date is required")
    @Column(name = "EVENT_DATE", nullable = false)
    private LocalDate eventDate;

    @NotNull(message = "Start time is required")
    @Column(name = "START_TIME", nullable = false)
    private LocalTime startTime;

    @Column(name = "END_TIME")
    private LocalTime endTime;

    @NotBlank(message = "Location is required")
    @Column(name = "LOCATION", nullable = false, length = 255)
    private String location;

    @Column(name = "EXPECTED_ATTENDEES")
    private Integer expectedAttendees;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false)
    private MeetingEventStatus status = MeetingEventStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    @NotNull(message = "Institution is required")
    private Institution institution;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "MEETING_EVENT_INVITE",
        joinColumns = @JoinColumn(name = "EVENT_FK"),
        inverseJoinColumns = @JoinColumn(name = "TEACHER_GROUP_FK")
    )
    private List<TeacherGroup> invitedTeacherGroups = new ArrayList<>();
}
