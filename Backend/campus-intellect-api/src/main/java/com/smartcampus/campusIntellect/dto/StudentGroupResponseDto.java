package com.smartcampus.campusIntellect.dto;

import lombok.Data;

import java.util.List;

@Data
public class StudentGroupResponseDto {
    private Long id;
    private String groupName;
    private String description;
    private String status;
    private Integer memberCount;
    private Long creatorId;
    private Long institutionId;
    private Long departmentId;
    private String departmentName;
    private Long subjectId;
    private String subjectName;
    private Long classId;
    private String className;
    private java.util.Date createdTime;
    private List<StudentMemberDto> members;
    private Integer activeStudentCount;
    private Integer inactiveStudentCount;
}
