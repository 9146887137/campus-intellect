package com.smartcampus.campusIntellect.campus.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Why an applicant turned a place down, which is worth knowing next intake. */
@Getter
@Setter
public class OfferDeclineRequest {

    @Size(max = 500, message = "reason must be at most 500 characters")
    private String reason;
}
