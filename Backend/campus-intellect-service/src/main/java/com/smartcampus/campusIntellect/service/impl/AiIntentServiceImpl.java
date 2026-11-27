package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.model.AiIntent;
import com.smartcampus.campusIntellect.repository.AiIntentRepository;
import com.smartcampus.campusIntellect.service.AiIntentService;
import com.smartcampus.campusIntellect.service.PromptTemplateService;
import com.smartcampus.campusIntellect.utils.TemplateRouteNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AiIntentServiceImpl implements AiIntentService {

    private static final Logger log = LoggerFactory.getLogger(AiIntentServiceImpl.class);

    @Autowired
    private AiIntentRepository aiIntentRepository;

    @Autowired
    private PromptTemplateService promptTemplateService;

    @Override
    public Optional<AiIntent> findMatchingIntent(String userInput) {
        if (userInput == null || userInput.isBlank()) return Optional.empty();

        String normalized = userInput.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        List<AiIntent> intents = aiIntentRepository.findAllByIsActiveTrueOrderByPriorityDesc();
        for (AiIntent intent : intents) {
            if (intent.getKeywords() == null) continue;
            String[] keywords = intent.getKeywords().split(",");
            for (String kw : keywords) {
                String k = kw.trim().toLowerCase();
                if (!k.isEmpty() && normalized.contains(k)) {
                    log.debug("Matched intent: {} for input: {}", intent.getTemplateRoute(), userInput);
                    return Optional.of(intent);
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<AiIntent> resolveIntent(String templateRoute, String entity, String intent) {
        if (entity != null && !entity.isBlank() && intent != null && !intent.isBlank()) {
            Optional<AiIntent> byPair = aiIntentRepository.findByEntityAndIntent(entity.trim(), intent.trim());
            if (byPair.isPresent()) {
                return byPair;
            }
        }
        String norm = templateRoute != null ? TemplateRouteNormalizer.normalize(templateRoute) : "";
        if (norm != null && !norm.isBlank()) {
            return aiIntentRepository.findFirstByTemplateRouteAndIsActiveTrueOrderByPriorityDesc(norm);
        }
        return Optional.empty();
    }

    @Override
    public String buildIntentRecordsForPrompt() {
        List<AiIntent> intents = aiIntentRepository.findAllByIsActiveTrueOrderByPriorityDesc();
        return intents.stream()
                .map(a -> String.format("%s|%s|%s|%s", a.getEntity(), a.getIntent(), a.getTemplateRoute(),
                        a.getDescription() != null ? a.getDescription() : ""))
                .collect(Collectors.joining("\n"));
    }

    @Override
    public Map<String, String> buildVariablesFromIntent(AiIntent intent) {
        Map<String, String> vars = new HashMap<>();
        vars.put("ENTITY", intent.getEntity() != null ? intent.getEntity() : "");
        vars.put("INTENT", intent.getIntent() != null ? intent.getIntent() : "");
        vars.put("TEMPLATE_ROUTE", intent.getTemplateRoute() != null ? intent.getTemplateRoute() : "");
        vars.put("DESCRIPTION", intent.getDescription() != null ? intent.getDescription() : "");
        vars.put("KEYWORDS", intent.getKeywords() != null ? intent.getKeywords() : "");
        return vars;
    }

    @Override
    public Optional<String> getPromptForUserInput(String userInput) {
        return findMatchingIntent(userInput)
                .map(intent -> {
                    String key = intent.getPromptTemplateKey() != null ? intent.getPromptTemplateKey() : "intent_system";
                    Map<String, String> vars = buildVariablesFromIntent(intent);
                    vars.put("USER_MESSAGE", userInput != null ? userInput : "");
                    vars.put("INTENT_RECORDS", buildIntentRecordsForPrompt());
                    return promptTemplateService.loadAndReplace(key, vars);
                });
    }
}
