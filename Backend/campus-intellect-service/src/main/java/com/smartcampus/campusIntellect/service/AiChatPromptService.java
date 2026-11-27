package com.smartcampus.campusIntellect.service;

import java.util.List;

/**
 * Provides AI chat prompts from static/prompts/ - no hardcoded prompts in code.
 */
public interface AiChatPromptService {

    String getWelcomeMessage();

    String getEmptyMessage();

    String getFallbackMessage();

    String getErrorMessage();

    List<String> getGreetingPatterns();

    /** System prompt for intent matching - uses intent_system.txt with {{INTENT_RECORDS}}, {{USER_MESSAGE}} */
    String getIntentSystemPrompt(String intentRecords, String userMessage);

    /** System prompt for greeting generation when no intent found - uses ai_chat_greeting_generate.txt */
    String getGreetingGeneratePrompt(String userMessage);

    /** Prompt for parameter extraction using entity parameter metadata from DB */
    String getEntityParamExtractPrompt(String userMessage, String paramSchemaJson, String existingBindingDataJson);

    /** System prompt for concise completion message after required slots are captured. */
    String getCompletionMessageSystemPrompt(String entity, String intent, String route, String capturedBindingJson);

    /** System prompt for premium missing-required-parameters guidance message. */
    String getMissingParamMessageSystemPrompt(String entity, String intent, String route,
                                              String missingLabelsJson, String capturedBindingJson);

    boolean isGreeting(String normalized);
}
