package com.smartcampus.campusIntellect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for content generation. Contains generated text with bullet points.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContentGenerationResponseDto {

    /**
     * Generated content (e.g. department description or event agenda) with proper points.
     */
    private String generatedText;
}
