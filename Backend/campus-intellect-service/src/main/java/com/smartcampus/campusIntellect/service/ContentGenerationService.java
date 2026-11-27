package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.ContentGenerationResponseDto;

/**
 * Service for generating content from prompt templates (e.g. department description, event agenda).
 * Replaces entity title in the prompt and returns generated text with bullet points.
 */
public interface ContentGenerationService {

    /**
     * Generate content using the prompt template identified by promptKey, with entityTitle substituted.
     *
     * @param promptKey    template key (e.g. department_description, event_agenda)
     * @param entityTitle  title to replace in the prompt (e.g. department name, event title)
     * @return response with generated text; empty if key invalid or generation fails
     */
    ContentGenerationResponseDto generate(String promptKey, String entityTitle);
}
