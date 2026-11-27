package com.smartcampus.campusIntellect.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.CommentRequestDto;
import com.smartcampus.campusIntellect.dto.CommentResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.enums.EntityType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/comment")
public interface CommentController {

    @PostMapping("/{entityType}/{entityId}")
    ResponseEntity<ResponseDto<CommentResponseDto>> addComment(
            @PathVariable @NotNull EntityType entityType,
            @PathVariable @NotNull Long entityId,
            @RequestBody @Valid CommentRequestDto request);

    @GetMapping("/{entityType}/{entityId}")
    ResponseEntity<ResponseDto<List<CommentResponseDto>>> getComments(
            @PathVariable @NotNull EntityType entityType,
            @PathVariable @NotNull Long entityId);

    @org.springframework.web.bind.annotation.PutMapping("/{id}")
    ResponseEntity<ResponseDto<CommentResponseDto>> updateComment(
            @PathVariable @NotNull Long id,
            @RequestBody @Valid CommentRequestDto request);

    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    ResponseEntity<ResponseDto<Void>> deleteComment(@PathVariable @NotNull Long id);
}
