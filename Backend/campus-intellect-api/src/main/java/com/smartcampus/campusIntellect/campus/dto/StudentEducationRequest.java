package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.EducationLevel;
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
 * One qualification a student held before this institution.
 *
 * <p>Sent as a whole list, because that is the only way a caller can say a row is gone: a
 * service working out which rows to keep from a partial list would be guessing at the one
 * thing the caller actually knows.
 */
@Getter
@Setter
public class StudentEducationRequest {

    @NotNull(message = "educationLevel is required")
    private EducationLevel educationLevel;

    @NotBlank(message = "boardOrUniversity is required")
    @Size(max = 200, message = "boardOrUniversity must be at most 200 characters")
    private String boardOrUniversity;

    @NotBlank(message = "institutionName is required")
    @Size(max = 200, message = "institutionName must be at most 200 characters")
    private String institutionName;

    @Size(max = 100, message = "stream must be at most 100 characters")
    private String stream;

    @Size(max = 40, message = "rollNumber must be at most 40 characters")
    private String rollNumber;

    /* The same window the column itself allows. A year the API accepts and the database
       refuses would reach a caller as a server error rather than as the correction it is. */
    @NotNull(message = "passingYear is required")
    @Min(value = 1950, message = "passingYear must be between 1950 and 2200")
    @Max(value = 2200, message = "passingYear must be between 1950 and 2200")
    private Integer passingYear;

    @DecimalMin(value = "0.0", message = "marksObtained cannot be negative")
    @DecimalMax(value = "999999.99", message = "marksObtained is larger than any mark can be")
    private BigDecimal marksObtained;

    @DecimalMin(value = "0.0", message = "marksTotal cannot be negative")
    @DecimalMax(value = "999999.99", message = "marksTotal is larger than any mark can be")
    private BigDecimal marksTotal;

    /**
     * Where the board grades rather than marks.
     *
     * <p>A grade point out of ten, which is what the column holds. A percentage typed here -
     * 79 for a first class - is refused rather than stored, because a 79 sitting in a grade
     * point column would be read later as a grade nobody could have been awarded.
     */
    @DecimalMin(value = "0.0", message = "cgpa cannot be negative")
    @DecimalMax(value = "10.0", message = "cgpa must be between 0 and 10; enter marks for a percentage")
    private BigDecimal cgpa;

    @Size(max = 60, message = "certificateNumber must be at most 60 characters")
    private String certificateNumber;

    /**
     * Whether the institution has seen the mark sheet.
     *
     * <p>Left out on an edit, what was already recorded is kept: an administrator correcting a
     * spelling should not quietly un-verify a qualification somebody checked.
     */
    private Boolean verified;

    @Size(max = 500, message = "remarks must be at most 500 characters")
    private String remarks;
}
