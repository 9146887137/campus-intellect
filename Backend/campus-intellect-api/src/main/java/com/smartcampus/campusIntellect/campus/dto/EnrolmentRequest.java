package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.AdmissionType;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * The handful of facts enrolling somebody adds to what the application already says.
 *
 * <p>Everything else - who they are, which programme, which batch - comes from the application
 * and the offer they accepted. A request that could name those would be a way to enrol somebody
 * onto a programme nobody offered them.
 */
@Getter
@Setter
public class EnrolmentRequest {

    /** Regular when it is left out. */
    private AdmissionType admissionType;

    /** Whether they are taking a place in the institution's accommodation. */
    private Boolean hosteller;

    private Boolean usesTransport;

    /**
     * Their roll number, where the institution gives one at admission.
     *
     * <p>Left out, the student simply has none yet: a roll number is often allotted after the
     * section is settled, and inventing one here would mean two sources for it.
     */
    @Size(max = 30, message = "rollNumber must be at most 30 characters")
    private String rollNumber;
}
