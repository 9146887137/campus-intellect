package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.AdmissionCycleStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** One intake, as a screen shows it. */
@Getter
@Setter
public class AdmissionCycleResponse {

    private String publicId;
    private String code;
    private String name;
    private LocalDate opensOn;
    private LocalDate closesOn;
    private BigDecimal applicationFee;
    private String currency;
    private Integer offerValidityDays;
    private Boolean online;
    private AdmissionCycleStatus status;

    /** How many applications have been filed under it. */
    private long applications;

    private Long rowVersion;
    private Long creator;
    private String creatorName;
    private LocalDateTime createdTime;
    private Long lastModifier;
    private String lastModifierName;
    private LocalDateTime modifiedTime;
}
