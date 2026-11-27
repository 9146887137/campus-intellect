package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.service.AiChatPromptService;
import com.smartcampus.campusIntellect.service.PromptTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Loads all AI chat prompts from static/prompts/ - no hardcoded strings.
 * Edit prompts in .txt files under static/prompts/ to change behavior.
 */
@Service
public class AiChatPromptServiceImpl implements AiChatPromptService {

    private static final String KEY_WELCOME = "ai_chat_welcome";
    private static final String KEY_EMPTY = "ai_chat_empty";
    private static final String KEY_FALLBACK = "ai_chat_fallback";
    private static final String KEY_ERROR = "ai_chat_error";
    private static final String KEY_GREETING_PATTERNS = "ai_chat_greeting_patterns";
    private static final String KEY_INTENT_SYSTEM = "intent_system";
    private static final String KEY_GREETING_GENERATE = "ai_chat_greeting_generate";
    private static final String KEY_ENTITY_PARAM_EXTRACT = "entity_param_extract";
    private static final String KEY_COMPLETION_MESSAGE = "ai_chat_completion_message";
    private static final String KEY_MISSING_PARAM_MESSAGE = "ai_chat_missing_param_message";

    @Autowired
    private PromptTemplateService promptTemplateService;

    @Override
    public String getWelcomeMessage() {
        return promptTemplateService.loadPrompt(KEY_WELCOME).trim();
    }

    @Override
    public String getEmptyMessage() {
        return promptTemplateService.loadPrompt(KEY_EMPTY).trim();
    }

    @Override
    public String getFallbackMessage() {
        return promptTemplateService.loadPrompt(KEY_FALLBACK).trim();
    }

    @Override
    public String getErrorMessage() {
        return promptTemplateService.loadPrompt(KEY_ERROR).trim();
    }

    @Override
    public List<String> getGreetingPatterns() {
        String content = promptTemplateService.loadPrompt(KEY_GREETING_PATTERNS);
        return Arrays.stream(content.split("\\n"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    @Override
    public String getIntentSystemPrompt(String intentRecords, String userMessage) {
        return promptTemplateService.loadAndReplace(KEY_INTENT_SYSTEM, Map.of(
                "INTENT_RECORDS", intentRecords != null ? intentRecords : "",
                "USER_MESSAGE", userMessage != null ? userMessage : "",
                "FALLBACK_MESSAGE", getFallbackMessage()
        ));
    }

    @Override
    public String getGreetingGeneratePrompt(String userMessage) {
        return promptTemplateService.loadAndReplace(KEY_GREETING_GENERATE, Map.of(
                "USER_MESSAGE", userMessage != null ? userMessage : ""
        ));
    }

    @Override
    public String getEntityParamExtractPrompt(String userMessage, String paramSchemaJson, String existingBindingDataJson) {
        return promptTemplateService.loadAndReplace(KEY_ENTITY_PARAM_EXTRACT, Map.of(
                "USER_MESSAGE", userMessage != null ? userMessage : "",
                "PARAM_SCHEMA_JSON", paramSchemaJson != null ? paramSchemaJson : "[]",
                "EXISTING_BINDING_DATA_JSON", existingBindingDataJson != null ? existingBindingDataJson : "{}"
        ));
    }

    @Override
    public String getCompletionMessageSystemPrompt(String entity, String intent, String route, String capturedBindingJson) {
        return promptTemplateService.loadAndReplace(KEY_COMPLETION_MESSAGE, Map.of(
                "ENTITY", entity != null ? entity : "",
                "INTENT", intent != null ? intent : "",
                "ROUTE", route != null ? route : "",
                "CAPTURED_BINDING_JSON", capturedBindingJson != null ? capturedBindingJson : "{}"
        ));
    }

    @Override
    public String getMissingParamMessageSystemPrompt(String entity, String intent, String route,
                                                     String missingLabelsJson, String capturedBindingJson) {
        return promptTemplateService.loadAndReplace(KEY_MISSING_PARAM_MESSAGE, Map.of(
                "ENTITY", entity != null ? entity : "",
                "INTENT", intent != null ? intent : "",
                "ROUTE", route != null ? route : "",
                "MISSING_LABELS_JSON", missingLabelsJson != null ? missingLabelsJson : "[]",
                "CAPTURED_BINDING_JSON", capturedBindingJson != null ? capturedBindingJson : "{}"
        ));
    }

    @Override
    public boolean isGreeting(String normalized) {
        if (normalized == null || normalized.isBlank()) return false;
        return getGreetingPatterns().stream().anyMatch(p ->
                normalized.equals(p) || normalized.startsWith(p + " "));
    }
}
