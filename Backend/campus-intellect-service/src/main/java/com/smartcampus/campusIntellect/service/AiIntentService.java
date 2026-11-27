package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.model.AiIntent;

import java.util.Map;
import java.util.Optional;

/**
 * Service for AI intent matching and prompt building.
 */
public interface AiIntentService {

    /**
     * Find best matching intent for user input (keyword-based match).
     */
    Optional<AiIntent> findMatchingIntent(String userInput);

    /**
     * Resolve DB intent after LLM classification (entity+intent first, then template route).
     * Used to attach {@code BINDING_DATA_JSON} (e.g. parameter schema) when keyword match did not fire.
     */
    Optional<AiIntent> resolveIntent(String templateRoute, String entity, String intent);

    /**
     * Build intent records string for system prompt (ENTITY|INTENT|TEMPLATE_ROUTE|DESCRIPTION).
     */
    String buildIntentRecordsForPrompt();

    /**
     * Build variable map from AiIntent for prompt replacement.
     */
    Map<String, String> buildVariablesFromIntent(AiIntent intent);

    /**
     * Get prompt with variables replaced from matching intent.
     */
    Optional<String> getPromptForUserInput(String userInput);
}
