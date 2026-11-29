package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.BatchStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * What opening an intake group needs.
 *
 * <p>The academic year is not here. A batch is admitted in the year the institution is
 * currently admitting to, which the calendar already knows, and asking an administrator to
 * restate it is asking them to get it wrong.
 */
@Getter
@Setter
public class BatchRequest {

    /** The programme this group is taking. */
    @NotBlank(message = "programPublicId is required")
    @Size(max = 26, message = "programPublicId must be at most 26 characters")
    private String programPublicId;

    /** What the institution calls it on a class list: B26, X-A-2025. */
    @NotBlank(message = "code is required")
    @Size(max = 30, message = "code must be at most 30 characters")
    private String code;

    @NotBlank(message = "name is required")
    @Size(max = 120, message = "name must be at most 120 characters")
    private String name;

    /**
     * How many places the group has.
     *
     * <p>Required, because a batch with no capacity cannot be admitted into and the institution
     * knows the number: it is the sanctioned intake for that year.
     */
    @NotNull(message = "intakeCapacity is required")
    @Min(value = 1, message = "intakeCapacity must be at least 1")
    @Max(value = 10000, message = "intakeCapacity must be at most 10000")
    private Integer intakeCapacity;

    /** The year they should finish. Worked out from the programme when it is left out. */
    @Min(value = 1900, message = "expectedGraduationYear must be a real year")
    @Max(value = 2200, message = "expectedGraduationYear must be a real year")
    private Integer expectedGraduationYear;

    /** Active when it is left out. */
    private BatchStatus status;
}
