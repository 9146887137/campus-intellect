package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.DepartmentStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * A department as the API reports it.
 *
 * <p>Carries the public identifier and leaves the database id out: the id is this service's own
 * numbering and nothing outside needs it.
 *
 * <p>{@code rowVersion} is returned so a caller can send it back on update and have a concurrent
 * edit rejected rather than silently overwritten.
 */
@Getter
@Setter
public class DepartmentResponse {

    private String publicId;
    private Long institutionId;
    /**
     * The faculty or school above this one, by public identifier, or null at the top level.
     *
     * <p>A public id rather than the numeric one the column holds: the numeric ids of
     * departments are not part of this contract, so a caller that wants to display or re-send a
     * parent has something it can actually use.
     */
    private String parentDepartmentPublicId;

    /**
     * The parent's name, so a list can show it without a second call.
     *
     * <p>Null when there is no parent. Resolved by the service rather than by the caller: the
     * parent may not be on the page being displayed, and a list should not have to fetch rows to
     * fill in a column.
     */
    private String parentDepartmentName;
    private String code;
    private String name;
    private String description;
    /**
     * Whether the department has nobody heading it.
     *
     * <p>The fact rather than the person: who the head is comes from the department's own head
     * endpoint, which carries their name and the date they were appointed, and an identifier
     * for a row on another table has no business in a list of departments.
     */
    private boolean headVacant;

    private String email;
    private String phone;
    private Integer establishedYear;
    private DepartmentStatus status;
    private Long rowVersion;

    /** Who created the row and when, for the audit column in the list. */
    private Long creator;
    private LocalDateTime createdTime;
    private Long lastModifier;
    private LocalDateTime modifiedTime;

    /**
     * The same two people by name, resolved from campus-core.
     *
     * <p>Null when core could not be asked. The ids above are what this service stores; these
     * are for a screen to show, and a screen should fall back to showing nothing rather than an
     * id nobody recognises.
     */
    private String creatorName;
    private String lastModifierName;
}
