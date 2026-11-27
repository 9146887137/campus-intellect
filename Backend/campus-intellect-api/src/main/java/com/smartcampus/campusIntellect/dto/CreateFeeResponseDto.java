package com.smartcampus.campusIntellect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateFeeResponseDto {

    /** Number of student fee records created */
    private int feesCreated;

    /** Number of students notified */
    private int studentsNotified;

    private String departmentName;

    private String className;

    private String feeName;
}
