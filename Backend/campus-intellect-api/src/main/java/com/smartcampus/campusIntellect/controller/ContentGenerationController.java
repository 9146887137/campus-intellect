package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.dto.ContentGenerationRequestDto;
import com.smartcampus.campusIntellect.dto.ContentGenerationResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * REST API for generic content generation (department description, event agenda).
 * Uses a single prompt template per promptKey and replaces entity title in the prompt.
 */
@RequestMapping("/content-generation")
public interface ContentGenerationController {

    /**
     * Generate text (e.g. description or agenda) from a prompt template with entity title replaced.
     *
     * @param request promptKey (e.g. department_description, event_agenda) and entityTitle
     * @return generated text with proper bullet points
     */
    @PostMapping("/generate")
    ResponseEntity<ResponseDto<ContentGenerationResponseDto>> generate(@RequestBody @Valid ContentGenerationRequestDto request);
}
