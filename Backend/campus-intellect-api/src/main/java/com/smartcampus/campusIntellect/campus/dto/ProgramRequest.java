package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.AcademicPattern;
import com.smartcampus.campusIntellect.campus.model.ProgramLevel;
import com.smartcampus.campusIntellect.campus.model.ProgramStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * What creating a programme needs.
 *
 * <p>"Programme" is this model's general word. In an engineering college it is B.Tech Computer
 * Science; in a school it is Class VIII; in an institute of technology it is a diploma in
 * electrical engineering; in a coaching institute it is a course. What makes them the same
 * thing is that students are admitted to one, it runs for a length of time, and it is divided
 * into terms - which is exactly what is asked for below.
 *
 * <p>The level says which kind it is, and the pattern says how its year is divided. Between
 * them, a school and a university are the same two rows with different values rather than two
 * models.
 *
 * <p>Neither the institute nor the institution appears: the server takes both from the token.
 */
@Getter
@Setter
public class ProgramRequest {

    /** The department that runs it. */
    @NotBlank(message = "departmentPublicId is required")
    @Size(max = 26, message = "departmentPublicId must be at most 26 characters")
    private String departmentPublicId;

    /** What the institution calls it: BTECH-CSE, X-A, DEE. */
    @NotBlank(message = "code is required")
    @Size(max = 20, message = "code must be at most 20 characters")
    private String code;

    @NotBlank(message = "name is required")
    @Size(max = 200, message = "name must be at most 200 characters")
    private String name;

    /**
     * Which kind of qualification it leads to.
     *
     * <p>PRIMARY and SECONDARY for a school, HIGHER_SECONDARY for a junior college, DIPLOMA
     * for a polytechnic, UNDERGRADUATE and POSTGRADUATE for a college, CERTIFICATE for a short
     * course. It is what lets one product serve all of them.
     */
    @NotNull(message = "level is required")
    private ProgramLevel level;

    /** ANNUAL for a school year, SEMESTER for most colleges, TRIMESTER where that is used. */
    private AcademicPattern academicPattern;

    /** How long it runs. 1 for a class, 4 for most engineering degrees, 0.5 for a short course. */
    @NotNull(message = "durationYears is required")
    @DecimalMin(value = "0.1", message = "durationYears must be greater than zero")
    @DecimalMax(value = "99.9", message = "durationYears must be at most 99.9")
    private BigDecimal durationYears;

    /**
     * How many terms there are in a year of it.
     *
     * <p>Two for a semester pattern, one for an annual one, three for a trimester. Worked out
     * from the pattern when it is left out, because those are the usual answers and an
     * institution should not have to say both.
     */
    @Min(value = 1, message = "termsPerYear must be at least 1")
    @Max(value = 6, message = "termsPerYear must be at most 6")
    private Integer termsPerYear;

    /** Where the institution counts credits. Schools do not. */
    @Min(value = 0, message = "totalCredits cannot be negative")
    @Max(value = 1000, message = "totalCredits must be at most 1000")
    private Integer totalCredits;

    /** How many students it takes in a year, where the institution has a sanctioned intake. */
    @Min(value = 0, message = "intakeCapacity cannot be negative")
    @Max(value = 10000, message = "intakeCapacity must be at most 10000")
    private Integer intakeCapacity;

    /** Active when it is left out. */
    private ProgramStatus status;
}
