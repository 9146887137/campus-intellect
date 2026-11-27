package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import com.smartcampus.campusIntellect.enums.ClassType;

@Data
public class ClassInfoResponseDto {
    private Long id;
    private String uniqueId;
    private Long institutionId;
    private String institutionName;
    private Long departmentId;
    private String departmentName;
    private String className;
    private Integer academicYear;
    private String section;
    private ClassType classType;
    private String description;
    private Integer maxStudents;
    private Long classTeacherId;
    private String classTeacherName;
}
