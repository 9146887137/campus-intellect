package com.smartcampus.campusIntellect.service;

import java.util.Map;

/**
 * Loads prompt templates from static/prompts folder and replaces variables.
 * Variables use {{VARIABLE_NAME}} syntax.
 */
public interface PromptTemplateService {

    /**
     * Load prompt by key (e.g. "enroll_student" loads enroll_student.txt)
     */
    String loadPrompt(String promptKey);

    /**
     * Replace variables in template. Keys: ENTITY, INTENT, TEMPLATE_ROUTE, DESCRIPTION, etc.
     */
    String replaceVariables(String template, Map<String, String> variables);

    /**
     * Load prompt and replace variables in one call
     */
    String loadAndReplace(String promptKey, Map<String, String> variables);
}
