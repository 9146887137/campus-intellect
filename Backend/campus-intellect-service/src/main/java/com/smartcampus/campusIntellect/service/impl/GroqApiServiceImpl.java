package com.smartcampus.campusIntellect.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcampus.campusIntellect.service.GroqApiService;
import com.smartcampus.campusIntellect.utils.TemplateRouteNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class GroqApiServiceImpl implements GroqApiService {

    private static final Logger log = LoggerFactory.getLogger(GroqApiServiceImpl.class);

    @Value("${groq.api.key:}")
    private String apiKey;

    @Value("${groq.api.url:https://api.groq.com/openai/v1/chat/completions}")
    private String apiUrl;

    @Value("${groq.api.model:llama-3.1-8b-instant}")
    private String model;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String chat(String systemPrompt, String userMessage) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Groq API key not configured");
            return "";
        }
        try {
            String requestBody = String.format("""
                {
                    "model": "%s",
                    "messages": [
                        {"role": "system", "content": "%s"},
                        {"role": "user", "content": "%s"}
                    ],
                    "temperature": 0.3,
                    "max_tokens": 512
                }
                """,
                model.replace("\"", "\\\""),
                escapeJson(systemPrompt),
                escapeJson(userMessage != null ? userMessage : ""));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.exchange(apiUrl, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode choices = root.path("choices");
                if (choices.isArray() && choices.size() > 0) {
                    return choices.get(0).path("message").path("content").asText("");
                }
            }
        } catch (Exception e) {
            log.error("Groq API error: {}", e.getMessage());
        }
        return "";
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    @Override
    public Map<String, Object> parseIntentResponse(String aiResponse) {
        Map<String, Object> result = new HashMap<>();
        result.put("templateRoute", "");
        result.put("entity", "");
        result.put("intent", "");
        result.put("description", "");
        result.put("rawResponse", aiResponse);

        if (aiResponse == null || aiResponse.isBlank()) return result;

        try {
            String cleaned = aiResponse.trim();
            int start = cleaned.indexOf('{');
            int end = cleaned.lastIndexOf('}');
            if (start >= 0 && end > start) {
                String json = cleaned.substring(start, end + 1);
                JsonNode node = objectMapper.readTree(json);
                if (node.has("templateRoute")) {
                    result.put("templateRoute", TemplateRouteNormalizer.normalize(node.get("templateRoute").asText("")));
                }
                if (node.has("entity")) result.put("entity", node.get("entity").asText(""));
                if (node.has("intent")) result.put("intent", node.get("intent").asText(""));
                if (node.has("description")) result.put("description", node.get("description").asText(""));
                if (node.has("bindingData") && node.get("bindingData").isObject()) {
                    Map<String, Object> bd = objectMapper.convertValue(
                            node.get("bindingData"), new TypeReference<Map<String, Object>>() {});
                    result.put("bindingData", bd != null ? bd : new HashMap<>());
                }
            }
        } catch (Exception e) {
            log.debug("Could not parse AI response as JSON: {}", e.getMessage());
        }
        return result;
    }
}
