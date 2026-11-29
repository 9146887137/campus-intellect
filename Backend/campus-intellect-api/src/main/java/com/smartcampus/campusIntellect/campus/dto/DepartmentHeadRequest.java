package com.smartcampus.campusIntellect.campus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Appoints somebody head of a department.
 *
 * <p>A public identifier, never an internal one: a caller that can name a row by its database
 * id can name rows it was never shown, and every other write in this API is the same way.
 *
 * <p>The institute is not here either. It comes from the caller's token, like everywhere else.
 */
@Getter
@Setter
public class DepartmentHeadRequest {

    /** The member of staff to appoint. */
    @NotBlank(message = "staffPublicId is required")
    @Size(max = 26, message = "staffPublicId must be at most 26 characters")
    private String staffPublicId;

    /**
     * The day the appointment takes effect. Today when it is left out.
     *
     * <p>Allowed to be in the past, because an appointment is often recorded after the meeting
     * that made it, and refusing that would push institutions into back-dating by hand.
     */
    private LocalDate effectiveFrom;
}
