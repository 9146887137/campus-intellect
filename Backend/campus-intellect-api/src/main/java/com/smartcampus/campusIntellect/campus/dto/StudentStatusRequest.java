package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Moves a student from one state to another.
 *
 * <p>Not an edit of a field: a change of status is a thing that happened on a day, for a
 * reason, decided by somebody. All three are kept, which is what lets the institution answer
 * "suspended since when, and why" a year later.
 */
@Getter
@Setter
public class StudentStatusRequest {

    @NotNull(message = "status is required")
    private StudentStatus status;

    /**
     * Why.
     *
     * <p>Insisted on for anything that takes a student off the rolls: somebody will be asked
     * about it, and "status changed" is not an answer.
     */
    @Size(max = 500, message = "reason must be at most 500 characters")
    private String reason;

    /** The day it takes effect. Today when it is left out. */
    private LocalDate effectiveDate;
}
