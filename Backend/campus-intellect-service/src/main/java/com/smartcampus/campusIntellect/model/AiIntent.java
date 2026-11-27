package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "AI_INTENT")
@Data
public class AiIntent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "ENTITY", nullable = false, length = 100)
    private String entity;

    @Column(name = "INTENT", nullable = false, length = 100)
    private String intent;

    @Column(name = "TEMPLATE_ROUTE", nullable = false, length = 100)
    private String templateRoute;

    @Column(name = "DESCRIPTION", length = 500)
    private String description;

    @Column(name = "PROMPT_TEMPLATE_KEY", length = 100)
    private String promptTemplateKey;

    @Column(name = "KEYWORDS", columnDefinition = "TEXT")
    private String keywords;

    @Column(name = "BINDING_DATA_JSON", columnDefinition = "TEXT")
    private String bindingDataJson;

    @Column(name = "PRIORITY")
    private Integer priority = 0;

    @Column(name = "IS_ACTIVE")
    private Boolean isActive = true;

    @Column(name = "CREATED_AT")
    private java.time.Instant createdAt;

    @Column(name = "UPDATED_AT")
    private java.time.Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = java.time.Instant.now();
        updatedAt = java.time.Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = java.time.Instant.now();
    }
}
