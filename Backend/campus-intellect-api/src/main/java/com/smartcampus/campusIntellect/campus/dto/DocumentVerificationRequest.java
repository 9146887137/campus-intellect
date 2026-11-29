package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.DocumentVerification;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * What checking a document comes to.
 *
 * <p>Who checked it and when are not here: both come from the caller's token and the clock,
 * which is what makes the check attributable rather than claimed.
 */
@Getter
@Setter
public class DocumentVerificationRequest {

    @NotNull(message = "status is required")
    private DocumentVerification status;

    /**
     * Why, where the answer is no.
     *
     * <p>Required by the service for a rejection or a resubmit: an applicant told only that
     * their document was refused cannot do anything about it.
     */
    @Size(max = 500, message = "reason must be at most 500 characters")
    private String reason;
}
