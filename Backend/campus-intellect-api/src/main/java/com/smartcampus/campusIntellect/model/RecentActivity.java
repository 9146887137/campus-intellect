package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.smartcampus.campusIntellect.enums.ActivityDashboardType;
import com.smartcampus.campusIntellect.enums.RecentActivityType;

@Entity
@Table(name = "RECENT_ACTIVITY", indexes = {
    @Index(name = "IDX_RA_INSTITUTION_TIME", columnList = "INSTITUTION_FK, CREATED_TIME"),
    @Index(name = "IDX_RA_DASHBOARD_TIME", columnList = "DASHBOARD_TYPE, INSTITUTION_FK, CREATED_TIME")
})
@Data
@EqualsAndHashCode(callSuper = false)
public class RecentActivity extends Base {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    private Institution institution;

    @Enumerated(EnumType.STRING)
    @Column(name = "ACTIVITY_TYPE", nullable = false, length = 50)
    private RecentActivityType activityType;

    @Enumerated(EnumType.STRING)
    @Column(name = "DASHBOARD_TYPE", nullable = false, length = 30)
    private ActivityDashboardType dashboardType;

    @Column(name = "TITLE", nullable = false, length = 255)
    private String title;

    @Column(name = "DESCRIPTION", length = 1000)
    private String description;

    @Column(name = "ENTITY_ID")
    private Long entityId;

    @Column(name = "ENTITY_TYPE", length = 50)
    private String entityType;

    @Column(name = "REFERENCE_ID", length = 100)
    private String referenceId;

    @Column(name = "ACTOR_NAME", length = 150)
    private String actorName;
}
