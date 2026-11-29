package com.smartcampus.campusIntellect.campus.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * One student's feedback on the teaching they received.
 *
 * <p>Five judgements rather than one, because a single figure hides the difference between a
 * teacher who explains badly and one who is never available - and the difference is the whole
 * point of asking.
 *
 * <p>The student is not named in the payload: the service takes them from the signed-in user,
 * so nobody can file feedback as somebody else.
 */
@Getter
@Setter
public class StaffFeedbackRequest {

    /** The offering the teaching happened on. */
    @NotBlank(message = "offeringPublicId is required")
    @Size(max = 26, message = "offeringPublicId must be at most 26 characters")
    private String offeringPublicId;

    @NotNull(message = "teachingScore is required")
    @Min(value = 1, message = "teachingScore must be between 1 and 5")
    @Max(value = 5, message = "teachingScore must be between 1 and 5")
    private Integer teachingScore;

    @NotNull(message = "clarityScore is required")
    @Min(value = 1, message = "clarityScore must be between 1 and 5")
    @Max(value = 5, message = "clarityScore must be between 1 and 5")
    private Integer clarityScore;

    @NotNull(message = "engagementScore is required")
    @Min(value = 1, message = "engagementScore must be between 1 and 5")
    @Max(value = 5, message = "engagementScore must be between 1 and 5")
    private Integer engagementScore;

    @NotNull(message = "fairnessScore is required")
    @Min(value = 1, message = "fairnessScore must be between 1 and 5")
    @Max(value = 5, message = "fairnessScore must be between 1 and 5")
    private Integer fairnessScore;

    @NotNull(message = "availabilityScore is required")
    @Min(value = 1, message = "availabilityScore must be between 1 and 5")
    @Max(value = 5, message = "availabilityScore must be between 1 and 5")
    private Integer availabilityScore;

    @Size(max = 1000, message = "comments must be at most 1000 characters")
    private String comments;
}
