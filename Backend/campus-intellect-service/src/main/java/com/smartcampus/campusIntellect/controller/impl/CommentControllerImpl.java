package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.CommentController;
import com.smartcampus.campusIntellect.dto.CommentRequestDto;
import com.smartcampus.campusIntellect.dto.CommentResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.enums.EntityType;
import com.smartcampus.campusIntellect.service.CommentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;

@RestController("commentController")
@RequestMapping("/comment")
public class CommentControllerImpl implements CommentController {

    @Autowired
    private CommentService commentService;

    @Override
    @PostMapping("/{entityType}/{entityId}")
    public ResponseEntity<ResponseDto<CommentResponseDto>> addComment(
            @PathVariable @NotNull EntityType entityType,
            @PathVariable @NotNull Long entityId,
            @RequestBody @Valid CommentRequestDto request) {
        try {
            CommentResponseDto response = commentService.addComment(entityType, entityId, request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Comment added successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @GetMapping("/{entityType}/{entityId}")
    public ResponseEntity<ResponseDto<List<CommentResponseDto>>> getComments(
            @PathVariable @NotNull EntityType entityType,
            @PathVariable @NotNull Long entityId) {
        try {
            List<CommentResponseDto> comments = commentService.getComments(entityType, entityId);
            return ResponseEntity.ok(new ResponseDto<>(comments, HttpStatus.OK.value(), "Comments retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @PutMapping("/{id}")
    public ResponseEntity<ResponseDto<CommentResponseDto>> updateComment(
            @PathVariable @NotNull Long id,
            @RequestBody @Valid CommentRequestDto request) {
        try {
            CommentResponseDto response = commentService.updateComment(id, request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Comment updated successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<ResponseDto<Void>> deleteComment(@PathVariable @NotNull Long id) {
        try {
            commentService.deleteComment(id);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Comment deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
