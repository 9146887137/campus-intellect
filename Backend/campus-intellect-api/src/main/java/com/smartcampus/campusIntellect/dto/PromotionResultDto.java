package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.util.List;

@Data
public class PromotionResultDto {
    private Long academicYearId;
    private String academicYearLabel;
    private Long nextAcademicYearId;
    private String nextAcademicYearLabel;
    private Integer totalStudents;
    private Integer promotedCount;
    private Integer detainedCount;
    private Integer graduatedCount;
    private Integer failedCount;
    private List<PromotionDetailDto> promotionDetails;
    private Boolean isDryRun;
}
