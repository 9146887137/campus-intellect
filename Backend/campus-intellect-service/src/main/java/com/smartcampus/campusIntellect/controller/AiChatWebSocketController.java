package com.smartcampus.campusIntellect.controller;

import com.smartcampus.campusIntellect.model.AiIntent;
import com.smartcampus.campusIntellect.service.AiChatPromptService;
import com.smartcampus.campusIntellect.service.AiIntentService;
import com.smartcampus.campusIntellect.service.DynamicCampusQueryService;
import com.smartcampus.campusIntellect.service.GroqApiService;
import com.smartcampus.campusIntellect.utils.TemplateRouteNormalizer;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WebSocket controller for AI chat.
 * - /ai.chat: Bidirectional async chat (send payload, receive via WebSocket)
 * - /ai.prompt: Reserved for generate-anything (e.g. generate forms, content)
 */
@Controller
public class AiChatWebSocketController {

    private static final Logger log = LoggerFactory.getLogger(AiChatWebSocketController.class);

    @Autowired
    private AiIntentService aiIntentService;

    @Autowired
    private GroqApiService groqApiService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private AiChatPromptService aiChatPromptService;

    @Autowired
    private DynamicCampusQueryService dynamicCampusQueryService;

    private final Map<String, PendingEntityState> pendingSlotStates = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** AI chat - bidirectional async messaging (session-based) */
    @MessageMapping("/ai.chat")
    public void handleChat(@Payload Map<String, Object> payload) {
        String sessionId = payload != null && payload.get("sessionId") != null ? payload.get("sessionId").toString() : null;
        String text = payload != null && payload.get("text") != null ? payload.get("text").toString() : null;
        if (text == null || text.isBlank()) {
            sendResponse(sessionId, null, aiChatPromptService.getEmptyMessage(), "");
            return;
        }
        processAndRespond(sessionId, text);
    }

    /** Generate-anything / prompt (e.g. generate forms, content) - kept separate from chat */
    @MessageMapping("/ai.prompt")
    public void handlePrompt(@Payload Map<String, Object> payload) {
        String sessionId = payload != null && payload.get("sessionId") != null ? payload.get("sessionId").toString() : null;
        String text = payload != null && payload.get("text") != null ? payload.get("text").toString() : null;
        if (text == null || text.isBlank()) {
            sendResponse(sessionId, null, aiChatPromptService.getEmptyMessage(), "");
            return;
        }
        processAndRespond(sessionId, text);
    }

    private void processAndRespond(String sessionId, String text) {
        try {
            String normalized = text.trim().toLowerCase();
            if (sessionId != null && !sessionId.isBlank() && handlePendingSlotState(sessionId, text)) {
                return;
            }
            if (aiChatPromptService.isGreeting(normalized)) {
                sendResponse(sessionId, null, aiChatPromptService.getWelcomeMessage(), "");
                return;
            }

            Optional<Map<String, Object>> dynamic = dynamicCampusQueryService.handleDynamicQueries(normalized, text);
            if (dynamic.isPresent()) {
                Map<String, Object> body = dynamic.get();
                String msg = (String) body.getOrDefault("message", "");
                String route = (String) body.getOrDefault("templateRoute", "");
                @SuppressWarnings("unchecked")
                Map<String, Object> action = (Map<String, Object>) body.get("action");
                sendResponse(sessionId, action, msg, route);
                return;
            }

            Optional<AiIntent> intentOpt = aiIntentService.findMatchingIntent(text);

            if (intentOpt.isPresent()) {
                AiIntent intent = intentOpt.get();
                String route = TemplateRouteNormalizer.normalize(intent.getTemplateRoute());
                String entity = intent.getEntity();
                String intentCode = intent.getIntent();
                String operationMessage = buildOperationMessage(route, intent.getDescription());
                Map<String, Object> action = new HashMap<>();
                action.put("templateRoute", route);
                action.put("entity", entity);
                action.put("intent", intentCode);
                action.put("description", operationMessage);
                Object parsedBinding = parseBindingData(intent.getBindingDataJson());
                Map<String, Object> bindingData = parsedBinding instanceof Map
                        ? new HashMap<>((Map<String, Object>) parsedBinding)
                        : new HashMap<>();
                action.put("message", operationMessage);

                List<Map<String, Object>> paramDefs = getParameterDefinitions(bindingData);
                if (!paramDefs.isEmpty()) {
                    bindingData = extractAndMergeBindingDataFromAi(text, paramDefs, bindingData);
                    List<String> missingParams = getMissingParams(bindingData, paramDefs);
                    action.put("bindingData", bindingData);
                    action.put("missingParams", missingParams);
                    if (!missingParams.isEmpty()) {
                        pendingSlotStates.put(sessionId, new PendingEntityState(route, entity, intentCode, bindingData, paramDefs));
                        sendResponse(sessionId, action,
                                buildMissingParamQuestion(entity, intentCode, route, bindingData, missingParams, paramDefs),
                                "");
                        return;
                    }
                } else {
                    action.put("bindingData", bindingData);
                }

                Map<String, Object> intentEnvelope = new HashMap<>();
                intentEnvelope.put("templateRoute", route);
                intentEnvelope.put("message", action.get("message"));
                intentEnvelope.put("action", action);
                dynamicCampusQueryService.enrichLlmResponseWithDepartmentAcademicsIfApplicable(intentEnvelope, text);
                sendResponse(sessionId,
                        (Map<String, Object>) intentEnvelope.get("action"),
                        String.valueOf(intentEnvelope.get("message")),
                        String.valueOf(intentEnvelope.get("templateRoute")));
                return;
            }

            String intentRecords = aiIntentService.buildIntentRecordsForPrompt();
            String systemPrompt = aiChatPromptService.getIntentSystemPrompt(intentRecords, text);
            String aiResponse = groqApiService.chat(systemPrompt, text);
            Map<String, Object> parsed = groqApiService.parseIntentResponse(aiResponse);

            String templateRoute = TemplateRouteNormalizer.normalize((String) parsed.get("templateRoute"));
            if (templateRoute != null && !templateRoute.isBlank()) {
                enrichParsedActionWithDbBindingAndSlots(sessionId, text, parsed, templateRoute);
                Map<String, Object> llmEnvelope = new HashMap<>();
                boolean paramsIncomplete = parsed.get("missingParams") instanceof List
                        && !((List<?>) parsed.get("missingParams")).isEmpty();
                llmEnvelope.put("templateRoute", paramsIncomplete ? "" : templateRoute);
                llmEnvelope.put("message", paramsIncomplete
                        ? buildMissingParamQuestion(
                                String.valueOf(parsed.getOrDefault("entity", "")),
                                String.valueOf(parsed.getOrDefault("intent", "")),
                                templateRoute,
                                parsed.get("bindingData") instanceof Map ? (Map<String, Object>) parsed.get("bindingData") : Map.of(),
                                (List<String>) parsed.get("missingParams"),
                                getParameterDefinitions(parsed.get("bindingData") instanceof Map
                                        ? (Map<String, Object>) parsed.get("bindingData")
                                        : Map.of()))
                        : parsed.get("description"));
                llmEnvelope.put("action", parsed);
                dynamicCampusQueryService.enrichLlmResponseWithDepartmentAcademicsIfApplicable(llmEnvelope, text);
                @SuppressWarnings("unchecked")
                Map<String, Object> actionOut = (Map<String, Object>) llmEnvelope.get("action");
                sendResponse(sessionId, actionOut,
                        String.valueOf(llmEnvelope.get("message")),
                        String.valueOf(llmEnvelope.get("templateRoute")));
            } else {
                String greetingSystemPrompt = aiChatPromptService.getGreetingGeneratePrompt(text);
                String greetingResponse = groqApiService.chat(greetingSystemPrompt, text);
                String message = greetingResponse != null && !greetingResponse.isBlank()
                        ? greetingResponse.trim()
                        : aiChatPromptService.getFallbackMessage();
                sendResponse(sessionId, null, message, "");
            }
        } catch (Exception e) {
            log.error("AI chat error: {}", e.getMessage());
            sendResponse(sessionId, null, aiChatPromptService.getErrorMessage(), "");
        }
    }

    /**
     * When the LLM returns entity/intent/route but keyword DB match did not run, merge
     * {@code AI_INTENT.BINDING_DATA_JSON} (parameter schema + defaults) and run slot extraction
     * so WebSocket clients receive {@code action.bindingData} with collected values.
     */
    private void enrichParsedActionWithDbBindingAndSlots(String sessionId, String userText,
                                                         Map<String, Object> parsed, String templateRoute) {
        String entity = String.valueOf(parsed.getOrDefault("entity", ""));
        String intentCode = String.valueOf(parsed.getOrDefault("intent", ""));
        Map<String, Object> binding = new HashMap<>();
        aiIntentService.resolveIntent(templateRoute, entity, intentCode).ifPresent(ai -> {
            Object o = parseBindingData(ai.getBindingDataJson());
            if (o instanceof Map<?, ?> m) {
                m.forEach((k, v) -> binding.put(String.valueOf(k), v));
            }
        });
        Object llmBd = parsed.get("bindingData");
        if (llmBd instanceof Map<?, ?> lm) {
            lm.forEach((k, v) -> {
                String key = String.valueOf(k);
                if ("parameters".equals(key) && binding.containsKey("parameters")) {
                    return;
                }
                binding.put(key, v);
            });
        }
        List<Map<String, Object>> paramDefs = getParameterDefinitions(binding);
        if (!paramDefs.isEmpty()) {
            Map<String, Object> merged = extractAndMergeBindingDataFromAi(userText, paramDefs, binding);
            List<String> missingParams = getMissingParams(merged, paramDefs);
            parsed.put("bindingData", merged);
            parsed.put("missingParams", missingParams);
            if (!missingParams.isEmpty() && sessionId != null && !sessionId.isBlank()) {
                pendingSlotStates.put(sessionId, new PendingEntityState(
                        templateRoute,
                        entity.isBlank() ? "UNKNOWN" : entity,
                        intentCode.isBlank() ? "NONE" : intentCode,
                        merged,
                        paramDefs
                ));
            }
        } else {
            parsed.put("bindingData", binding);
            parsed.remove("missingParams");
        }
    }

    private void sendResponse(String sessionId, Map<String, Object> action, String message, String templateRoute) {
        Map<String, Object> response = new HashMap<>();
        response.put("sessionId", sessionId);
        response.put("message", message);
        response.put("templateRoute", templateRoute != null ? templateRoute : "");
        response.put("action", action);
        if (action != null && action.get("bindingData") instanceof Map<?, ?> bd) {
            response.put("bindingData", bd);
        }
        String destination = sessionId != null && !sessionId.isBlank()
                ? "/topic/ai.response." + sessionId
                : "/topic/ai.response";
        messagingTemplate.convertAndSend(destination, response);
    }

    private Object parseBindingData(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(json, Map.class);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean handlePendingSlotState(String sessionId, String text) {
        PendingEntityState pending = pendingSlotStates.get(sessionId);
        if (pending == null) return false;

        Map<String, Object> merged = extractAndMergeBindingDataFromAi(text, pending.paramDefs(), pending.bindingData());
        List<String> missingParams = getMissingParams(merged, pending.paramDefs());

        Map<String, Object> action = new HashMap<>();
        action.put("templateRoute", pending.route());
        action.put("entity", pending.entity());
        action.put("intent", pending.intent());
        action.put("bindingData", merged);
        action.put("missingParams", missingParams);
        action.put("description", buildOperationMessage(pending.route(), null));

        if (missingParams.isEmpty()) {
            pendingSlotStates.remove(sessionId);
            String finalMessage = buildAiCompletionMessage(
                    pending.entity(),
                    pending.intent(),
                    pending.route(),
                    merged
            );
            sendResponse(sessionId, action,
                    finalMessage,
                    pending.route());
            return true;
        }

        sendResponse(sessionId, action, buildMissingParamQuestion(
                pending.entity(), pending.intent(), pending.route(), merged, missingParams, pending.paramDefs()), "");
        return true;
    }

    private List<Map<String, Object>> getParameterDefinitions(Map<String, Object> bindingData) {
        Object definitions = bindingData.get("parameters");
        if (!(definitions instanceof List<?> defs)) return List.of();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object item : defs) {
            if (item instanceof Map<?, ?> raw) {
                Map<String, Object> def = new HashMap<>();
                raw.forEach((k, v) -> def.put(String.valueOf(k), v));
                if (def.get("key") != null) result.add(def);
            }
        }
        return result;
    }

    private Map<String, Object> extractAndMergeBindingDataFromAi(String userText, List<Map<String, Object>> paramDefs, Map<String, Object> currentBinding) {
        try {
            String schemaJson = objectMapper.writeValueAsString(paramDefs);
            String existingBindingJson = objectMapper.writeValueAsString(currentBinding != null ? currentBinding : Map.of());
            String prompt = aiChatPromptService.getEntityParamExtractPrompt(userText, schemaJson, existingBindingJson);
            String llmResponse = groqApiService.chat(prompt, userText);
            if (llmResponse == null || llmResponse.isBlank()) return currentBinding;
            Map<String, Object> parsed = objectMapper.readValue(llmResponse, new TypeReference<Map<String, Object>>() {});
            Object extracted = parsed.get("bindingData");
            if (extracted instanceof Map<?, ?> map) {
                map.forEach((k, v) -> currentBinding.put(String.valueOf(k), v));
            }
        } catch (Exception ignored) {
            // keep current values on parse/extract issues
        }
        applyGenericExtractionFallback(userText, paramDefs, currentBinding);
        return currentBinding;
    }

    /**
     * Generic non-hardcoded fallback:
     * - tries key/label based extraction from message
     * - if still nothing captured and message is a short value, assigns it to first missing required slot
     */
    private void applyGenericExtractionFallback(String userText, List<Map<String, Object>> paramDefs, Map<String, Object> currentBinding) {
        if (userText == null || userText.isBlank() || paramDefs == null || paramDefs.isEmpty()) return;
        String text = userText.trim();
        boolean updated = false;

        for (Map<String, Object> def : paramDefs) {
            String key = String.valueOf(def.getOrDefault("key", "")).trim();
            if (key.isBlank() || !isBlank(currentBinding.get(key))) continue;
            String label = String.valueOf(def.getOrDefault("label", key)).trim();
            String type = String.valueOf(def.getOrDefault("type", "text")).trim().toLowerCase(Locale.ROOT);

            String raw = extractByAliases(text, key, label);
            if (raw.isBlank()) continue;

            String normalized = normalizeByType(raw, type);
            if (!normalized.isBlank()) {
                currentBinding.put(key, normalized);
                updated = true;
            }
        }

        if (updated) return;

        List<String> missing = getMissingParams(currentBinding, paramDefs);
        if (missing.isEmpty()) return;
        String firstMissing = missing.get(0);
        Map<String, Object> firstDef = null;
        for (Map<String, Object> d : paramDefs) {
            if (firstMissing.equals(String.valueOf(d.getOrDefault("key", "")))) {
                firstDef = d;
                break;
            }
        }
        String type = firstDef != null
                ? String.valueOf(firstDef.getOrDefault("type", "text")).toLowerCase(Locale.ROOT)
                : "text";
        if (isLikelySingleValueInput(text)) {
            String normalized = normalizeByType(text, type);
            if (!normalized.isBlank()) {
                currentBinding.put(firstMissing, normalized);
            }
        }
    }

    private String extractByAliases(String text, String key, String label) {
        List<String> aliases = new ArrayList<>();
        aliases.add(key);
        aliases.add(humanizeKey(key));
        if (label != null && !label.isBlank()) aliases.add(label);
        for (String alias : aliases) {
            if (alias == null || alias.isBlank()) continue;
            String regex = "(?i)(?:\\b" + Pattern.quote(alias.trim()) + "\\b)\\s*(?:is|=|:)?\\s*([^,;\\n]+)";
            Matcher m = Pattern.compile(regex).matcher(text);
            if (m.find()) {
                return m.group(1).trim();
            }
        }
        return "";
    }

    private String humanizeKey(String key) {
        if (key == null) return "";
        return key.replaceAll("([a-z])([A-Z])", "$1 $2")
                .replace('_', ' ')
                .trim()
                .toLowerCase(Locale.ROOT);
    }

    private boolean isLikelySingleValueInput(String text) {
        if (text == null) return false;
        String t = text.trim();
        if (t.isBlank()) return false;
        if (t.equalsIgnoreCase("yes") || t.equalsIgnoreCase("no")) return false;
        return t.split("\\s+").length <= 8;
    }

    private String normalizeByType(String raw, String type) {
        if (raw == null) return "";
        String v = raw.trim();
        if (v.isBlank()) return "";
        if ("date".equals(type)) {
            String d = normalizeDateToken(v);
            return d.isBlank() ? v : d;
        }
        if ("time".equals(type)) {
            String t = normalizeTimeToken(v);
            return t.isBlank() ? v : t;
        }
        return v;
    }

    private void applyHeuristicExtraction(String userText, List<Map<String, Object>> paramDefs, Map<String, Object> currentBinding) {
        if (userText == null || userText.isBlank() || paramDefs == null || paramDefs.isEmpty()) return;
        String text = userText.trim();
        String lower = text.toLowerCase(Locale.ROOT);
        boolean hasTitle = hasParam(paramDefs, "title");
        boolean hasStartDate = hasParam(paramDefs, "startDate");
        boolean hasEndDate = hasParam(paramDefs, "endDate");
        boolean hasDate = hasParam(paramDefs, "date");
        boolean hasDob = hasParam(paramDefs, "dateOfBirth");
        boolean hasStartTime = hasParam(paramDefs, "startTime");
        boolean hasEndTime = hasParam(paramDefs, "endTime");
        boolean hasPhone = hasParam(paramDefs, "phoneNumber");
        boolean hasDepartment = hasParam(paramDefs, "department");
        boolean hasClassInfo = hasParam(paramDefs, "classInfo");

        if (hasTitle && isBlank(currentBinding.get("title"))) {
            String inferredTitle = inferTitle(text);
            if (!inferredTitle.isBlank()) currentBinding.put("title", inferredTitle);
        }

        if (hasStartDate) {
            String s = extractDateByHint(text, "(?i)(?:start\\s*date|from|on)\\s*(?:is\\s*)?([a-zA-Z0-9\\-\\s]+)");
            if (!s.isBlank()) currentBinding.put("startDate", s);
        }
        if (hasEndDate) {
            String e = extractDateByHint(text, "(?i)(?:end\\s*date|to|till|until)\\s*(?:is\\s*)?([a-zA-Z0-9\\-\\s]+)");
            if (!e.isBlank()) currentBinding.put("endDate", e);
        }
        if (hasDate && isBlank(currentBinding.get("date"))) {
            String d = extractAnyDate(text);
            if (!d.isBlank()) currentBinding.put("date", d);
        }
        if (hasDob && isBlank(currentBinding.get("dateOfBirth"))) {
            String dob = extractDateByHint(text, "(?i)(?:date\\s*of\\s*birth|dob|birth\\s*date|born\\s*on)\\s*(?:is\\s*)?([a-zA-Z0-9\\-\\s]+)");
            if (dob.isBlank()) dob = extractAnyDate(text);
            if (!dob.isBlank()) currentBinding.put("dateOfBirth", dob);
        }
        if (hasStartTime) {
            String st = extractTimeByHint(text, "(?i)(?:start\\s*time|from)\\s*(?:is\\s*)?([0-9: ]{1,8}(?:am|pm)?)");
            if (!st.isBlank()) currentBinding.put("startTime", st);
        }
        if (hasEndTime) {
            String et = extractTimeByHint(text, "(?i)(?:end\\s*time|to)\\s*(?:is\\s*)?([0-9: ]{1,8}(?:am|pm)?)");
            if (!et.isBlank()) currentBinding.put("endTime", et);
        }

        // If only one time exists in text and startTime is required, use it.
        if (hasStartTime && isBlank(currentBinding.get("startTime"))) {
            String t = extractAnyTime(lower);
            if (!t.isBlank()) currentBinding.put("startTime", t);
        }
        if (hasPhone && isBlank(currentBinding.get("phoneNumber"))) {
            String phone = extractPhoneNumber(text);
            if (!phone.isBlank()) currentBinding.put("phoneNumber", phone);
        }
        if (hasDepartment && isBlank(currentBinding.get("department"))) {
            String dept = extractFieldValueByHint(text, "(?i)(?:department|dept)\\s*(?:is\\s*)?([a-zA-Z0-9 &\\-]+)");
            if (!dept.isBlank()) currentBinding.put("department", dept);
        }
        if (hasClassInfo && isBlank(currentBinding.get("classInfo"))) {
            String cls = extractFieldValueByHint(text, "(?i)(?:class|section|year)\\s*(?:is\\s*)?([a-zA-Z0-9 &\\-]+)");
            if (!cls.isBlank()) currentBinding.put("classInfo", cls);
        }
    }

    private boolean hasParam(List<Map<String, Object>> defs, String key) {
        for (Map<String, Object> d : defs) {
            if (key.equals(String.valueOf(d.getOrDefault("key", "")))) return true;
        }
        return false;
    }

    private String inferTitle(String text) {
        String cleaned = text.replaceAll("[\\r\\n]+", " ").trim();
        if (cleaned.isBlank()) return "";
        String beforeStart = cleaned.split("(?i)\\b(start\\s*date|end\\s*date|start\\s*time|end\\s*time|from|to|on)\\b")[0].trim();
        String candidate = beforeStart.isBlank() ? cleaned : beforeStart;
        candidate = candidate.replaceAll("(?i)^\\s*(create|new|event|meeting)\\s*", "").trim();
        if (candidate.length() > 2 && candidate.length() <= 80) return candidate;
        return "";
    }

    private String extractDateByHint(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        while (m.find()) {
            String parsed = normalizeDateToken(m.group(1));
            if (!parsed.isBlank()) return parsed;
        }
        return "";
    }

    private String extractAnyDate(String text) {
        Matcher m = Pattern.compile("(?i)(\\d{1,2}[\\-/]\\d{1,2}(?:[\\-/]\\d{2,4})?|\\d{1,2}\\s+[a-zA-Z]{3,9}(?:\\s+\\d{2,4})?)").matcher(text);
        while (m.find()) {
            String parsed = normalizeDateToken(m.group(1));
            if (!parsed.isBlank()) return parsed;
        }
        return "";
    }

    private String normalizeDateToken(String token) {
        if (token == null) return "";
        String t = token.trim().replaceAll("\\s+", " ");
        if (t.matches("\\d{4}-\\d{2}-\\d{2}")) return t;
        List<DateTimeFormatter> withYear = List.of(
                DateTimeFormatter.ofPattern("d-M-uuuu"),
                DateTimeFormatter.ofPattern("d/M/uuuu"),
                DateTimeFormatter.ofPattern("d-M-uu"),
                DateTimeFormatter.ofPattern("d/M/uu"),
                DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH),
                DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH)
        );
        for (DateTimeFormatter f : withYear) {
            try {
                LocalDate d = LocalDate.parse(t, f);
                return d.format(DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (DateTimeParseException ignored) {
            }
        }
        try {
            LocalDate d = LocalDate.parse(
                    t + " " + LocalDate.now().getYear(),
                    DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH)
            );
            return d.format(DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException ignored) {
        }
        try {
            LocalDate d = LocalDate.parse(
                    t + " " + LocalDate.now().getYear(),
                    DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH)
            );
            return d.format(DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException ignored) {
        }
        return "";
    }

    private String extractTimeByHint(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        while (m.find()) {
            String parsed = normalizeTimeToken(m.group(1));
            if (!parsed.isBlank()) return parsed;
        }
        return "";
    }

    private String extractAnyTime(String text) {
        Matcher m = Pattern.compile("(?i)(\\d{1,2}(?::\\d{2})?\\s*(?:am|pm)|\\d{1,2}:\\d{2})").matcher(text);
        while (m.find()) {
            String parsed = normalizeTimeToken(m.group(1));
            if (!parsed.isBlank()) return parsed;
        }
        return "";
    }

    private String normalizeTimeToken(String token) {
        if (token == null) return "";
        String t = token.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        Matcher ampm = Pattern.compile("^(\\d{1,2})(?::(\\d{2}))?(am|pm)$").matcher(t);
        if (ampm.matches()) {
            int h = Integer.parseInt(ampm.group(1));
            int m = ampm.group(2) != null ? Integer.parseInt(ampm.group(2)) : 0;
            if (h == 12) h = 0;
            if ("pm".equals(ampm.group(3))) h += 12;
            return String.format("%02d:%02d", h, m);
        }
        Matcher hhmm = Pattern.compile("^(\\d{1,2}):(\\d{2})$").matcher(t);
        if (hhmm.matches()) {
            int h = Integer.parseInt(hhmm.group(1));
            int m = Integer.parseInt(hhmm.group(2));
            if (h >= 0 && h <= 23 && m >= 0 && m <= 59) return String.format("%02d:%02d", h, m);
        }
        return "";
    }

    private String extractPhoneNumber(String text) {
        Matcher m = Pattern.compile("(?<!\\d)(\\d{10})(?!\\d)").matcher(text.replaceAll("\\s+", ""));
        if (m.find()) return m.group(1);
        Matcher spaced = Pattern.compile("(?<!\\d)(\\d[\\d\\s\\-]{8,14}\\d)(?!\\d)").matcher(text);
        if (spaced.find()) {
            String digits = spaced.group(1).replaceAll("\\D", "");
            if (digits.length() >= 10) return digits.substring(digits.length() - 10);
        }
        return "";
    }

    private String extractFieldValueByHint(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        if (m.find()) {
            String v = m.group(1).trim();
            v = v.replaceAll("(?i)\\b(start\\s*date|end\\s*date|start\\s*time|end\\s*time)\\b.*$", "").trim();
            v = v.replaceAll("(?i)\\bdepartment\\b$", "").trim();
            if (!v.isBlank()) return v;
        }
        return "";
    }

    private List<String> getMissingParams(Map<String, Object> bindingData, List<Map<String, Object>> paramDefs) {
        List<String> missing = new ArrayList<>();
        for (Map<String, Object> def : paramDefs) {
            String key = String.valueOf(def.getOrDefault("key", ""));
            boolean required = Boolean.parseBoolean(String.valueOf(def.getOrDefault("required", false)));
            if (required && !key.isBlank() && isBlank(bindingData.get(key))) {
                missing.add(key);
            }
        }
        return missing;
    }

    private boolean isBlank(Object value) {
        return value == null || value.toString().trim().isEmpty();
    }

    private String buildMissingParamQuestion(String entity, String intent, String route,
                                             Map<String, Object> bindingData,
                                             List<String> missingParams,
                                             List<Map<String, Object>> paramDefs) {
        if (missingParams == null || missingParams.isEmpty()) {
            return "Share the remaining required details and I will complete this for you.";
        }
        Map<String, String> labelsByKey = new HashMap<>();
        for (Map<String, Object> def : paramDefs) {
            String key = String.valueOf(def.getOrDefault("key", ""));
            String label = String.valueOf(def.getOrDefault("label", key));
            if (!key.isBlank()) labelsByKey.put(key, label);
        }
        List<String> labels = new ArrayList<>();
        for (String p : missingParams) {
            labels.add(labelsByKey.getOrDefault(p, p));
        }
        try {
            Map<String, Object> compact = new HashMap<>();
            if (bindingData != null) {
                bindingData.forEach((k, v) -> {
                    if (!"parameters".equals(k) && !"missingParams".equals(k)) {
                        compact.put(k, v);
                    }
                });
            }
            String labelsJson = objectMapper.writeValueAsString(labels);
            String bindingJson = objectMapper.writeValueAsString(compact);
            String systemPrompt = aiChatPromptService.getMissingParamMessageSystemPrompt(entity, intent, route, labelsJson, bindingJson);
            String userPrompt = "Generate missing fields follow-up message.";
            String ai = groqApiService.chat(systemPrompt, userPrompt);
            if (ai != null && !ai.isBlank()) return ai.trim();
        } catch (Exception ignored) {
        }
        return "To continue, share these details: " + String.join(", ", labels) + ".";
    }

    private String buildAiCompletionMessage(String entity, String intent, String route, Map<String, Object> bindingData) {
        try {
            Map<String, Object> compact = new HashMap<>();
            if (bindingData != null) {
                bindingData.forEach((k, v) -> {
                    if (!"parameters".equals(k) && !"missingParams".equals(k)) {
                        compact.put(k, v);
                    }
                });
            }
            String bindingJson = objectMapper.writeValueAsString(compact);
            String systemPrompt = aiChatPromptService.getCompletionMessageSystemPrompt(entity, intent, route, bindingJson);
            String userPrompt = "Generate completion message.";
            String ai = groqApiService.chat(systemPrompt, userPrompt);
            if (ai != null && !ai.isBlank()) return ai.trim();
        } catch (Exception ignored) {
        }
        return "Great, I captured your details and prepared everything.";
    }

    private record PendingEntityState(String route, String entity, String intent, Map<String, Object> bindingData, List<Map<String, Object>> paramDefs) {}

    private String buildOperationMessage(String route, String rawDescription) {
        String description = rawDescription != null ? rawDescription.trim() : "";
        if (!description.isBlank() && !isGenericDescription(description)) {
            return description;
        }

        if ("create-event".equals(route) || "schedule-meeting".equals(route)) {
            return "Opening Event and Meeting Scheduler. Add title, date, time, and participants to continue.";
        }
        if ("create-department".equals(route)) {
            return "Opening Department Setup form. Enter department name, code, and details to create it.";
        }
        if ("students-list".equals(route)) {
            return "Opening Students Directory. You can search, filter, and manage student profiles.";
        }
        if ("teachers-list".equals(route)) {
            return "Opening Teachers Directory. Review faculty details and manage teacher records.";
        }
        if ("departments-list".equals(route)) {
            return "Opening Departments List. Review, search, and manage departments from one place.";
        }
        if ("lecture-planner".equals(route)) {
            return "Opening Lecture Planner. Configure class, subject, timing, and subtasks before publishing.";
        }
        if ("meeting-events-calendar".equals(route)) {
            return "Opening Events Calendar. View schedules and manage upcoming meetings and events.";
        }
        if ("tasks-list".equals(route)) {
            return "Opening Task Board. Track assignments, deadlines, and progress in one view.";
        }

        String prettyRoute = (route == null || route.isBlank()) ? "requested screen"
                : route.replace('-', ' ').trim();
        String titled = prettyRoute.substring(0, 1).toUpperCase() + prettyRoute.substring(1);
        return "Opening " + titled + ". You can continue this operation from here.";
    }

    private boolean isGenericDescription(String description) {
        String normalized = description.toLowerCase();
        return normalized.contains("create a new event or meeting")
                || normalized.startsWith("opening ")
                || normalized.contains("open ")
                || normalized.contains("requested component")
                || normalized.contains("execute")
                || normalized.split("\\s+").length < 6;
    }
}
