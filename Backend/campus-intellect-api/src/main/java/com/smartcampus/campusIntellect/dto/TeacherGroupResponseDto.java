package com.smartcampus.campusIntellect.dto;

import lombok.Data;
import java.util.List;

@Data
public class TeacherGroupResponseDto {
    private Long id;
    private String groupName;
    private String description;
    private String status;
    private Integer memberCount;
    private Long creatorId;
    private Long departmentId;
    private String departmentName;
    private java.util.Date createdTime;
    private List<TeacherMemberDto> members;
    private Integer activeTeacherCount;
    private Integer inactiveTeacherCount;
}

