package com.smartcampus.campusIntellect.service;

import java.util.Map;

/**
 * Service for calling Groq AI API.
 */
public interface GroqApiService {

    /**
     * Send chat completion request to Groq API.
     * @param systemPrompt System/context prompt
     * @param userMessage User message
     * @return AI response text
     */
    String chat(String systemPrompt, String userMessage);

    /**
     * Parse AI response to extract entity, intent, templateRoute, description.
     */
    Map<String, Object> parseIntentResponse(String aiResponse);
}
