package com.smartcampus.campusIntellect.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.dto.CommentRequestDto;
import com.smartcampus.campusIntellect.dto.CommentResponseDto;
import com.smartcampus.campusIntellect.enums.EntityType;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Comment;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.CommentRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.MeetingEventRepository;
import com.smartcampus.campusIntellect.service.CommentService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;

@Service
public class CommentServiceImpl implements CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private MeetingEventRepository meetingEventRepository;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @Override
    @Transactional
    public CommentResponseDto addComment(EntityType entityType, Long entityId, CommentRequestDto request) {
        User author = securityContextUtils.getCurrentUser();
        if (author == null) {
            throw new BusinessException("You must be logged in to add a comment");
        }

        Institution institution = securityContextUtils.getCurrentUserInstitution();
        if (institution == null) {
            Long instId = securityContextUtils.getCurrentUserInstitutionId();
            institution = instId != null ? institutionRepository.findByLongId(instId).orElse(null) : null;
        }
        if (institution == null) {
            throw new BusinessException("User must belong to an institution to add comments");
        }

        if (entityType == EntityType.EVENT) {
            if (!meetingEventRepository.existsById(entityId)) {
                throw new BusinessException("Event not found with id: " + entityId);
            }
        }

        Comment comment = new Comment();
        comment.setEntityType(entityType);
        comment.setEntityId(entityId);
        comment.setCommentText(request.getCommentText().trim());
        comment.setAuthor(author);
        comment.setInstitution(institution);

        Comment saved = commentRepository.save(comment);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentResponseDto> getComments(EntityType entityType, Long entityId) {
        return commentRepository.findByEntityTypeAndEntityId(entityType, entityId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CommentResponseDto updateComment(Long id, CommentRequestDto request) {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("You must be logged in to edit a comment");
        }
        Comment comment = commentRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Comment not found with id: " + id));
        if (!comment.getAuthor().getId().equals(currentUser.getId())) {
            throw new BusinessException("You can only edit your own comments");
        }
        comment.setCommentText(request.getCommentText().trim());
        Comment saved = commentRepository.save(comment);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void deleteComment(Long id) {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("You must be logged in to delete a comment");
        }
        Comment comment = commentRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Comment not found with id: " + id));
        if (!comment.getAuthor().getId().equals(currentUser.getId())) {
            throw new BusinessException("You can only delete your own comments");
        }
        commentRepository.delete(comment);
    }

    private CommentResponseDto mapToResponse(Comment c) {
        CommentResponseDto dto = new CommentResponseDto();
        dto.setId(c.getId());
        dto.setEntityType(c.getEntityType().name());
        dto.setEntityId(c.getEntityId());
        dto.setCommentText(c.getCommentText());
        if (c.getAuthor() != null) {
            dto.setAuthorId(c.getAuthor().getId());
            String fn = c.getAuthor().getFirstName();
            String ln = c.getAuthor().getLastName();
            dto.setAuthorDisplayName(fn != null && ln != null ? fn + " " + ln : (fn != null ? fn : c.getAuthor().getUsername()));
        }
        dto.setCreatedTime(c.getCreatedTime());
        return dto;
    }
}
