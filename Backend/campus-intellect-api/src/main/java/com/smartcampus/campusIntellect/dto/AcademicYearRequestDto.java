package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class AcademicYearRequestDto {
    private String yearLabel;           // e.g., "2023-2024"
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean isActive;
    private Boolean isCurrent;
    private String description;
    private Double minPassingCgpa;
    private Double minAttendancePercentage;
}
