package com.smartcampus.campusIntellect.campus.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * One qualification somebody holds, as a caller sends it.
 *
 * <p>Sent as part of a list, for the same reason addresses are: an education history is
 * replaced as a whole, because a partial update cannot say which degree was removed.
 *
 * <p>Whether a certificate has been seen is not here. That is the institution's judgement of
 * the evidence, recorded by whoever checked it, and not something the record's subject or the
 * form that creates them may assert.
 */
@Getter
@Setter
public class QualificationRequest {

    /** BACHELOR, MASTER, MPHIL, PHD, DIPLOMA or CERTIFICATION. */
    @NotBlank(message = "level is required")
    @Pattern(regexp = "^(BACHELOR|MASTER|MPHIL|PHD|DIPLOMA|CERTIFICATION)$",
             message = "level must be BACHELOR, MASTER, MPHIL, PHD, DIPLOMA or CERTIFICATION")
    private String level;

    @NotBlank(message = "degree is required")
    @Size(max = 100, message = "degree must be at most 100 characters")
    private String degree;

    @Size(max = 120, message = "discipline must be at most 120 characters")
    private String discipline;

    @Size(max = 200, message = "institutionName must be at most 200 characters")
    private String institutionName;

    @Size(max = 200, message = "universityName must be at most 200 characters")
    private String universityName;

    @Min(value = 1900, message = "completionYear must be 1900 or later")
    @Max(value = 2100, message = "completionYear must be 2100 or earlier")
    private Integer completionYear;

    @DecimalMin(value = "0.0", message = "percentage cannot be negative")
    @DecimalMax(value = "100.0", message = "percentage cannot be above 100")
    private BigDecimal percentage;
}
