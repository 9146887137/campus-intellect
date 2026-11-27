package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.AiChatController;
import com.smartcampus.campusIntellect.model.AiIntent;
import com.smartcampus.campusIntellect.model.Subject;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.repository.SubjectRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.service.AiChatPromptService;
import com.smartcampus.campusIntellect.service.AiIntentService;
import com.smartcampus.campusIntellect.service.DynamicCampusQueryService;
import com.smartcampus.campusIntellect.service.GroqApiService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;
import com.smartcampus.campusIntellect.utils.TemplateRouteNormalizer;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController("aiChatRestController")
public class AiChatControllerImpl implements AiChatController {

    @Autowired
    private AiIntentService aiIntentService;

    @Autowired
    private GroqApiService groqApiService;

    @Autowired
    private AiChatPromptService aiChatPromptService;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private DynamicCampusQueryService dynamicCampusQueryService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public ResponseEntity<Map<String, Object>> processPrompt(java.util.Map<String, String> payload) {
        String text = payload != null ? payload.get("text") : null;
        Map<String, Object> response = new HashMap<>();
        response.put("message", "");
        response.put("templateRoute", "");
        response.put("action", null);

        if (text == null || text.isBlank()) {
            response.put("message", aiChatPromptService.getEmptyMessage());
            return ResponseEntity.ok(response);
        }

        String normalized = text.trim().toLowerCase();
        if (aiChatPromptService.isGreeting(normalized)) {
            response.put("message", aiChatPromptService.getWelcomeMessage());
            return ResponseEntity.ok(response);
        }

        Optional<Map<String, Object>> dynamicResponse = dynamicCampusQueryService.handleDynamicQueries(normalized, text);
        if (dynamicResponse.isPresent()) {
            return ResponseEntity.ok(dynamicResponse.get());
        }

        try {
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
                List<Map<String, Object>> paramDefs = getParameterDefinitions(bindingData);
                if (!paramDefs.isEmpty()) {
                    bindingData = extractAndMergeBindingDataFromAi(text, paramDefs, bindingData);
                    List<String> missingParams = getMissingParams(bindingData, paramDefs);
                    action.put("bindingData", bindingData);
                    action.put("missingParams", missingParams);
                    response.put("action", action);
                    response.put("templateRoute", missingParams.isEmpty() ? route : "");
                    response.put("message", missingParams.isEmpty()
                            ? buildAiCompletionMessage(entity, intentCode, route, bindingData)
                            : buildMissingParamQuestion(entity, intentCode, route, bindingData, missingParams, paramDefs));
                    return ResponseEntity.ok(response);
                }
                action.put("bindingData", bindingData);
                response.put("action", action);
                response.put("templateRoute", route);
                response.put("message", operationMessage);
                dynamicCampusQueryService.enrichLlmResponseWithDepartmentAcademicsIfApplicable(response, text);
                return ResponseEntity.ok(response);
            }

            String intentRecords = aiIntentService.buildIntentRecordsForPrompt();
            String systemPrompt = aiChatPromptService.getIntentSystemPrompt(intentRecords, text);
            String aiResponse = groqApiService.chat(systemPrompt, text);
            Map<String, Object> parsed = groqApiService.parseIntentResponse(aiResponse);

            String templateRoute = TemplateRouteNormalizer.normalize((String) parsed.get("templateRoute"));
            if (templateRoute != null && !templateRoute.isBlank()) {
                enrichParsedActionWithDbBindingForRest(text, parsed, templateRoute);
                @SuppressWarnings("unchecked")
                List<String> missingParams = parsed.get("missingParams") instanceof List
                        ? (List<String>) parsed.get("missingParams")
                        : List.of();
                Map<String, Object> bindingForDefs = parsed.get("bindingData") instanceof Map
                        ? (Map<String, Object>) parsed.get("bindingData")
                        : Map.of();
                List<Map<String, Object>> paramDefs = getParameterDefinitions(bindingForDefs);
                boolean paramsIncomplete = !missingParams.isEmpty();
                response.put("action", parsed);
                response.put("templateRoute", paramsIncomplete ? "" : templateRoute);
                response.put("message", paramsIncomplete
                        ? buildMissingParamQuestion(
                                String.valueOf(parsed.getOrDefault("entity", "")),
                                String.valueOf(parsed.getOrDefault("intent", "")),
                                templateRoute,
                                parsed.get("bindingData") instanceof Map ? (Map<String, Object>) parsed.get("bindingData") : Map.of(),
                                missingParams,
                                paramDefs)
                        : (!paramDefs.isEmpty()
                                ? buildAiCompletionMessage(
                                String.valueOf(parsed.getOrDefault("entity", "")),
                                String.valueOf(parsed.getOrDefault("intent", "")),
                                templateRoute,
                                parsed.get("bindingData") instanceof Map
                                        ? (Map<String, Object>) parsed.get("bindingData")
                                        : Map.of()
                        )
                                : String.valueOf(parsed.getOrDefault("description", ""))));
                dynamicCampusQueryService.enrichLlmResponseWithDepartmentAcademicsIfApplicable(response, text);
            } else {
                // No intent found - use greeting-generation prompt (replaces user message in system prompt)
                String greetingSystemPrompt = aiChatPromptService.getGreetingGeneratePrompt(text);
                String greetingResponse = groqApiService.chat(greetingSystemPrompt, text);
                response.put("message", greetingResponse != null && !greetingResponse.isBlank()
                        ? greetingResponse.trim()
                        : aiChatPromptService.getFallbackMessage());
            }
        } catch (Exception e) {
            response.put("message", aiChatPromptService.getErrorMessage());
        }
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<Map<String, Object>> generateLectureAssistant(Map<String, Object> payload) {
        Map<String, Object> response = new HashMap<>();
        Long institutionId = securityContextUtils.getCurrentUserInstitutionId();
        if (institutionId == null) {
            response.put("message", "Unable to identify institution for current user.");
            return ResponseEntity.badRequest().body(response);
        }

        String topic = payload != null && payload.get("topic") != null ? payload.get("topic").toString() : "";
        String objective = payload != null && payload.get("objective") != null ? payload.get("objective").toString() : "";
        Long subjectId = parseLong(payload != null ? payload.get("subjectId") : null);

        Subject subject = null;
        if (subjectId != null) {
            subject = subjectRepository.findById(subjectId).orElse(null);
        }

        String subjectName = subject != null ? subject.getSubjectName() : (topic.isBlank() ? "Lecture" : topic);
        Teacher suggestedTeacher = selectBestTeacherForSubject(institutionId, subjectName, subject);

        String planPrompt = """
                You are an academic planning assistant for HOD.
                Create concise teaching plan output for one lecture.
                Return plain text with:
                - One line objective.
                - 6 bullet subtasks prefixed with "- ".
                - 3 short checkpoints prefixed with "Checkpoint:".
                Keep it practical and teacher-executable.
                """;
        String userPrompt = String.format("Subject: %s\nObjective: %s\nContext: %s",
                subjectName,
                objective != null ? objective : "",
                topic != null ? topic : "");
        String generated = groqApiService.chat(planPrompt, userPrompt);
        if (generated == null || generated.isBlank()) {
            generated = "- Introduce topic and expected outcomes\n"
                    + "- Explain core concept with classroom example\n"
                    + "- Run guided practice questions\n"
                    + "- Conduct short student activity\n"
                    + "- Assign recap task and homework\n"
                    + "- Review understanding and collect doubts\n"
                    + "Checkpoint: Topic coverage completed\n"
                    + "Checkpoint: Student activity submitted\n"
                    + "Checkpoint: Doubts recorded for next class";
        }

        List<String> subtasks = new ArrayList<>();
        for (String line : generated.split("\\n")) {
            String trimmed = line != null ? line.trim() : "";
            if (!trimmed.isBlank()) {
                subtasks.add(trimmed);
            }
        }

        response.put("subjectName", subjectName);
        response.put("description", "Lecture plan for " + subjectName);
        response.put("subtasks", subtasks);
        response.put("suggestedTeacherId", suggestedTeacher != null ? suggestedTeacher.getId() : null);
        response.put("suggestedTeacherName", suggestedTeacher != null ? (suggestedTeacher.getFirstName() + " " + suggestedTeacher.getLastName()).trim() : null);
        response.put("titleSuggestion", "Lecture: " + subjectName);
        response.put("templateRoute", "lecture-planner");
        response.put("message", "Lecture plan generated successfully.");
        return ResponseEntity.ok(response);
    }

    private Teacher selectBestTeacherForSubject(Long institutionId, String subjectName, Subject subject) {
        if (subject != null && subject.getSubjectTeacher() != null) {
            return subject.getSubjectTeacher();
        }
        List<Teacher> teachers = teacherRepository.findAllByInstitutionId(institutionId);
        if (teachers == null || teachers.isEmpty()) return null;
        String normalizedSubject = subjectName != null ? subjectName.toLowerCase() : "";
        Teacher best = null;
        int bestScore = 0;
        for (Teacher teacher : teachers) {
            int score = 0;
            String specialization = teacher.getSpecialization() != null ? teacher.getSpecialization().toLowerCase() : "";
            String qualification = teacher.getQualification() != null ? teacher.getQualification().toLowerCase() : "";
            if (!normalizedSubject.isBlank() && specialization.contains(normalizedSubject)) score += 3;
            if (!normalizedSubject.isBlank() && qualification.contains(normalizedSubject)) score += 1;
            if (score > bestScore) {
                bestScore = score;
                best = teacher;
            }
        }
        return bestScore > 0 ? best : teachers.get(0);
    }

    private Long parseLong(Object value) {
        if (value == null) return null;
        try {
            return Long.parseLong(value.toString());
        } catch (Exception ex) {
            return null;
        }
    }

    /** Same as WebSocket: merge DB intent binding schema when LLM path matched but keywords did not. */
    private void enrichParsedActionWithDbBindingForRest(String userText, Map<String, Object> parsed, String templateRoute) {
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
        } else {
            parsed.put("bindingData", binding);
            parsed.remove("missingParams");
        }
    }

    private Object parseBindingData(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(json, Map.class);
        } catch (Exception e) {
            return null;
        }
    }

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

    private List<Map<String, Object>> getParameterDefinitions(Map<String, Object> bindingData) {
        Object definitions = bindingData.get("parameters");
        if (!(definitions instanceof List<?> defs)) return List.of();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object item : defs) {
            if (item instanceof Map<?, ?> raw) {
                Map<String, Object> def = new HashMap<>();
                raw.forEach((k, v) -> def.put(String.valueOf(k), v));
                if (def.get("key") != null) {
                    result.add(def);
                }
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
            // Keep existing data if extraction fails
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
        if (hasStartTime && isBlank(currentBinding.get("startTime"))) {
            String t = extractAnyTime(text);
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
        return candidate.length() > 2 && candidate.length() <= 80 ? candidate : "";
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
}
