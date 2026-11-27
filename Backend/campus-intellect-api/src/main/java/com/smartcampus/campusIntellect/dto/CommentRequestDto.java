package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CommentRequestDto {

    @NotBlank(message = "Comment text is required")
    @Size(max = 200, message = "Comment must not exceed 200 characters")
    private String commentText;
}
