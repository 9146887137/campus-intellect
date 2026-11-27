package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class AdmissionTrendDto {
    private LocalDate date;
    private String period; // "Week 1", "January", etc.
    private Long registrations;
    private Long completions;
    private Long pending;
}
