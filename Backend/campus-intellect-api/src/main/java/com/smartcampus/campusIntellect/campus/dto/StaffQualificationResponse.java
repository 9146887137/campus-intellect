package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** One qualification a member of staff holds. */
@Getter
@Setter
public class StaffQualificationResponse {

    /** BACHELOR, MASTER, MPHIL, PHD, DIPLOMA or CERTIFICATION. */
    private String level;

    private String degree;
    private String discipline;

    /** Where they studied. */
    private String institutionName;

    /** Who awarded it, where that differs from where they studied. */
    private String universityName;
    private Integer completionYear;
    private BigDecimal percentage;

    /**
     * Whether the institution has seen the certificate.
     *
     * <p>Shown plainly, because an unverified qualification is a different thing from a
     * verified one and a profile that hides the difference is misleading.
     */
    private boolean verified;
}
