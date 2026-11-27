package com.smartcampus.campusIntellect.dto;

import lombok.Data;

import java.util.Date;

@Data
public class CommentResponseDto {

    private Long id;
    private String entityType;
    private Long entityId;
    private String commentText;
    private Long authorId;
    private String authorDisplayName;
    private Date createdTime;
}
