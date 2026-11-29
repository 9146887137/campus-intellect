package com.smartcampus.campusIntellect.campus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * What a form has in front of it, for the assistant to write from.
 *
 * <p>The draft, not the saved record. A description is wanted most when a department is being
 * created and there is nothing saved yet, and when one is being edited the person wants a
 * description of what they have just typed - not of what was there before they started.
 *
 * <p>Only the name is required; the rest sharpens the result where it is known.
 */
@Getter
@Setter
public class DepartmentDraftRequest {

    /** What the department is to be called. Nothing useful can be written without it. */
    @NotBlank(message = "name is required")
    @Size(max = 150, message = "name must be at most 150 characters")
    private String name;

    @Size(max = 20, message = "code must be at most 20 characters")
    private String code;

    @Size(max = 20, message = "status must be at most 20 characters")
    private String status;

    /** The department above this one, by name, when the form has chosen one. */
    @Size(max = 150, message = "parentDepartmentName must be at most 150 characters")
    private String parentDepartmentName;

    private Integer establishedYear;
}
