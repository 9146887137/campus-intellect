package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.dto.ContentGenerationResponseDto;
import com.smartcampus.campusIntellect.repository.ContentPromptKeyRepository;
import com.smartcampus.campusIntellect.service.ContentGenerationService;
import com.smartcampus.campusIntellect.service.GroqApiService;
import com.smartcampus.campusIntellect.service.PromptTemplateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Generates content (e.g. department description, event agenda) by loading a prompt template,
 * replacing the entity title, and calling the LLM. Formats response as bullet points.
 */
@Service
public class ContentGenerationServiceImpl implements ContentGenerationService {

    private static final Logger log = LoggerFactory.getLogger(ContentGenerationServiceImpl.class);
    private static final String SYSTEM_PROMPT = "You are a helpful assistant. Respond only with the requested content using bullet points (•). No extra commentary or introduction.";
    private static final String PLACEHOLDER_ENTITY_TITLE = "ENTITY_TITLE";

    private final ContentPromptKeyRepository contentPromptKeyRepository;
    private final PromptTemplateService promptTemplateService;
    private final GroqApiService groqApiService;

    public ContentGenerationServiceImpl(
            ContentPromptKeyRepository contentPromptKeyRepository,
            PromptTemplateService promptTemplateService,
            GroqApiService groqApiService) {
        this.contentPromptKeyRepository = contentPromptKeyRepository;
        this.promptTemplateService = promptTemplateService;
        this.groqApiService = groqApiService;
    }

    @Override
    public ContentGenerationResponseDto generate(String promptKey, String entityTitle) {
        if (promptKey == null || promptKey.isBlank() || entityTitle == null || entityTitle.isBlank()) {
            log.warn("Content generation skipped: promptKey or entityTitle is blank");
            return ContentGenerationResponseDto.builder().generatedText("").build();
        }
        String key = promptKey.trim();
        if (!contentPromptKeyRepository.isAllowed(key)) {
            log.warn("Content generation skipped: invalid promptKey={}", key);
            return ContentGenerationResponseDto.builder().generatedText("").build();
        }

        String userPrompt = promptTemplateService.loadAndReplace(key, Map.of(PLACEHOLDER_ENTITY_TITLE, entityTitle.trim()));
        if (userPrompt == null || userPrompt.isBlank()) {
            log.warn("Content generation skipped: empty template for key={}", key);
            return ContentGenerationResponseDto.builder().generatedText("").build();
        }

        String raw = groqApiService.chat(SYSTEM_PROMPT, userPrompt);
        String generatedText = formatAsBulletPoints(raw);
        return ContentGenerationResponseDto.builder().generatedText(generatedText).build();
    }

    private static String formatAsBulletPoints(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String line : trimmed.split("\\r?\\n")) {
            String lineTrimmed = line.trim();
            if (lineTrimmed.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("\n");
            }
            if (lineTrimmed.startsWith("•") || lineTrimmed.startsWith("-") || lineTrimmed.matches("^\\d+[.)]\\s.*")) {
                sb.append(lineTrimmed);
            } else {
                sb.append("• ").append(lineTrimmed);
            }
        }
        return sb.toString();
    }
}
