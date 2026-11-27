package com.smartcampus.campusIntellect.dto;

import lombok.Data;

@Data
public class LectureSubtaskGenerateRequestDto {
    private String topic;
    private String syllabusUnit;
    private String subjectName;
    private String objective;
}
