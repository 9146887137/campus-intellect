package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.smartcampus.campusIntellect.enums.EntityType;

@Entity
@Table(name = "COMMENT")
@Data
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Comment extends Base {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Entity type is required")
    @Column(name = "ENTITY_TYPE", nullable = false)
    private EntityType entityType;

    @NotNull(message = "Entity ID is required")
    @Column(name = "ENTITY_ID", nullable = false)
    private Long entityId;

    @NotBlank(message = "Comment text is required")
    @Size(max = 200, message = "Comment must not exceed 200 characters")
    @Column(name = "COMMENT_TEXT", nullable = false, length = 200)
    private String commentText;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "AUTHOR_FK", nullable = false)
    @NotNull(message = "Author is required")
    private User author;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    @NotNull(message = "Institution is required")
    private Institution institution;
}
