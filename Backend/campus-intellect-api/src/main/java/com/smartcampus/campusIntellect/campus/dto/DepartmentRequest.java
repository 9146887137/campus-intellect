package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.DepartmentStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * What a caller sends to create or update a department.
 *
 * <p>Deliberately not the entity. The entity carries things a caller must never set - the
 * tenant, the audit columns, the row version, the soft-delete marker - and accepting it directly
 * would let a request write any of them.
 *
 * <p>Neither the institute nor the institution is here, and that is the point: both come from
 * the signed-in user by way of campus-core. A caller works inside their own institute and
 * nowhere else, so there is no payload field through which they could file a department
 * somewhere they do not belong.
 */
@Getter
@Setter
public class DepartmentRequest {

    /**
     * The faculty or school above this one, by public identifier. Optional.
     *
     * <p>Takes the same identifier a list response carries, so a caller can send back what it
     * was given. The service turns it into the numeric reference the column holds, and refuses
     * one that does not belong to the caller's institute.
     */
    @Size(max = 26, message = "parentDepartmentPublicId must be at most 26 characters")
    private String parentDepartmentPublicId;

    /**
     * Short code, unique per institute.
     *
     * <p>Constrained to upper-case letters, digits and dashes: it is used in codes elsewhere and
     * in URLs, and letting through spaces or punctuation makes both ambiguous.
     */
    @NotBlank(message = "code is required")
    @Size(max = 20, message = "code must be at most 20 characters")
    @Pattern(regexp = "^[A-Z0-9-]+$",
             message = "code may contain only upper-case letters, digits and dashes")
    private String code;

    @NotBlank(message = "name is required")
    @Size(max = 150, message = "name must be at most 150 characters")
    private String name;

    private String description;

    @Email(message = "email must be a valid address")
    @Size(max = 255, message = "email must be at most 255 characters")
    private String email;

    /**
     * Contact number in international form, such as +912212345678.
     *
     * <p>The pattern matches the database's own CHECK constraint. Without it here, a plain local
     * number passes validation and is refused by the database instead - a 500 with a constraint
     * name in it, where the caller should have been told which field to fix.
     *
     * <p>An empty string is accepted and stored as null: a form that submits an untouched field
     * is saying the department has no number, not sending an invalid one.
     */
    @Size(max = 20, message = "phone must be at most 20 characters")
    @Pattern(regexp = "^$|^\\+[1-9][0-9]{7,14}$",
             message = "phone must be in international form, for example +912212345678")
    private String phone;

    /**
     * Year the department was founded.
     *
     * <p>Bounded rather than left open: a typo of 219 or 20255 is far more likely than a genuine
     * department founded before 1800, and an unbounded year makes every report that groups by it
     * nonsense.
     */
    @Min(value = 1800, message = "establishedYear must be 1800 or later")
    @Max(value = 2200, message = "establishedYear must be 2200 or earlier")
    private Integer establishedYear;

    /** Defaults to ACTIVE on create when the caller says nothing. */
    private DepartmentStatus status;
}
