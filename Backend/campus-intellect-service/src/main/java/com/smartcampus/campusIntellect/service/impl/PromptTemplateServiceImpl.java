package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.service.PromptTemplateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PromptTemplateServiceImpl implements PromptTemplateService {

    private static final Logger log = LoggerFactory.getLogger(PromptTemplateServiceImpl.class);
    private static final String PROMPTS_BASE = "static/prompts/";
    private static final Pattern VAR_PATTERN = Pattern.compile("\\{\\{([^}]+)\\}\\}");

    private final Map<String, String> cache = new ConcurrentHashMap<>();

    @Override
    public String loadPrompt(String promptKey) {
        return cache.computeIfAbsent(promptKey, k -> {
            String path = PROMPTS_BASE + k + ".txt";
            try {
                ClassPathResource resource = new ClassPathResource(path);
                if (!resource.exists()) {
                    log.warn("Prompt template not found: {}", path);
                    return "";
                }
                try (InputStream is = resource.getInputStream()) {
                    return new String(is.readAllBytes(), StandardCharsets.UTF_8);
                }
            } catch (IOException e) {
                log.error("Failed to load prompt {}: {}", path, e.getMessage());
                return "";
            }
        });
    }

    @Override
    public String replaceVariables(String template, Map<String, String> variables) {
        if (template == null || variables == null) return template;
        String result = template;
        Matcher m = VAR_PATTERN.matcher(template);
        while (m.find()) {
            String varName = m.group(1).trim();
            String value = variables.getOrDefault(varName, "");
            result = result.replace("{{" + varName + "}}", value);
        }
        return result;
    }

    @Override
    public String loadAndReplace(String promptKey, Map<String, String> variables) {
        String template = loadPrompt(promptKey);
        return replaceVariables(template, variables);
    }
}
