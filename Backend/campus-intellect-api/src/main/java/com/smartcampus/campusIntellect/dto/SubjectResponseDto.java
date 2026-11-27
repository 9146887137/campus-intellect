package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import com.smartcampus.campusIntellect.enums.AcademicType;

@Data
public class SubjectResponseDto {
    private Long id;
    private String uniqueId;
    private Long classId;
    private String className;
    private String subjectName;
    private String subjectCode;
    private AcademicType academicType;
    private String description;
    private Integer credits;
    private Integer maxMarks;
    private Long subjectTeacherId;
    private String subjectTeacherName;
}
