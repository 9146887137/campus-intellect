package com.smartcampus.campusIntellect.service;

import java.util.List;

import com.smartcampus.campusIntellect.dto.CommentRequestDto;
import com.smartcampus.campusIntellect.dto.CommentResponseDto;
import com.smartcampus.campusIntellect.enums.EntityType;

public interface CommentService {

    CommentResponseDto addComment(EntityType entityType, Long entityId, CommentRequestDto request);

    List<CommentResponseDto> getComments(EntityType entityType, Long entityId);

    CommentResponseDto updateComment(Long id, CommentRequestDto request);

    void deleteComment(Long id);
}
