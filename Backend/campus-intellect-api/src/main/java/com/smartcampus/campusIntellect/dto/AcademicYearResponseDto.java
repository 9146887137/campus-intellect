package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class AcademicYearResponseDto {
    private Long id;
    private String uniqueId;
    private Long institutionId;
    private String yearLabel;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean isActive;
    private Boolean isCurrent;
    private String description;
    private Double minPassingCgpa;
    private Double minAttendancePercentage;
    private Boolean promotionCompleted;
    private LocalDate promotionDate;
    private Long totalStudents;
    private Long promotedStudents;
    private Long detainedStudents;
    private Long graduatedStudents;
}
