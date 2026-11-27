package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class LectureSubtaskDto {
    private Long id;
    private int sortOrder;
    private String title;
    private String description;
    private boolean aiGenerated;
}
