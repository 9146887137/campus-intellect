package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.EmergencySupport;
import com.smartcampus.campusIntellect.model.MeetingEvent;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.EmergencySupportRepository;
import com.smartcampus.campusIntellect.repository.MeetingEventRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;
import com.smartcampus.campusIntellect.utils.TemplateRouteNormalizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Fast-path campus queries (no LLM) + helpers to resolve department-scoped routes with bindingData.
 * Used by REST and WebSocket AI chat so routing and payloads stay identical.
 */
@Service
public class DynamicCampusQueryService {

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private MeetingEventRepository meetingEventRepository;

    @Autowired
    private EmergencySupportRepository emergencySupportRepository;

    @Autowired
    private GroqApiService groqApiService;

    /**
     * @return non-empty full chat response map when a dynamic rule matches; otherwise empty.
     */
    public Optional<Map<String, Object>> handleDynamicQueries(String normalizedMessage, String originalMessage) {
        if (normalizedMessage == null || normalizedMessage.isBlank()) {
            return Optional.empty();
        }
        Long institutionId = securityContextUtils.getCurrentUserInstitutionId();
        String displayName = Optional.ofNullable(securityContextUtils.getCurrentUserDisplayName()).orElse("there");
        if (institutionId == null) {
            return Optional.empty();
        }

        String compact = normalizedMessage.replaceAll("[^a-z0-9\\s]", " ").replaceAll("\\s+", " ").trim();

        boolean asksScheduleLectureOrWork = hasAny(compact,
                "schedule lecture", "scheduel lecture", "schedule class", "schedule work",
                "work on this week", "assign task this week", "open schedule form", "open scheduling form");
        if (asksScheduleLectureOrWork) {
            Map<String, Object> response = baseResponse();
            response.put("templateRoute", "lecture-planner");
            response.put("message", String.format(
                    "Hi %s, opening the lecture planning form. Plan day-wise classes, align to syllabus, assign teachers, and add AI subtasks.",
                    displayName));
            return Optional.of(response);
        }

        boolean asksDepartmentAcademics = indicatesDepartmentAcademicsIntent(compact);
        if (asksDepartmentAcademics) {
            if (hasAny(compact, "all department", "all departments", "every department")) {
                List<Department> allDepts = departmentRepository.findDepartMentsByInstituteId(institutionId);
                Map<String, Object> response = baseResponse();
                response.put("templateRoute", "departments-list");
                response.put("message", String.format(
                        "Hi %s, opening your departments list. Pick a department, then tap Manage subjects.%s",
                        displayName, buildDepartmentNameHint(allDepts)));
                return Optional.of(response);
            }
            List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institutionId);
            Department matched = findMatchingDepartmentUnambiguous(compact, departments);
            if (matched != null) {
                Map<String, Object> binding = departmentAcademicsBinding(institutionId, matched);
                Map<String, Object> action = new HashMap<>();
                action.put("templateRoute", "department-academics");
                action.put("bindingData", binding);
                Map<String, Object> response = baseResponse();
                response.put("templateRoute", "department-academics");
                response.put("message", String.format(
                        "Hi %s, opening Department Academics for %s — add subjects per class and assign teachers from this department.",
                        displayName, matched.getName()));
                response.put("action", action);
                return Optional.of(response);
            }
            Map<String, Object> response = baseResponse();
            response.put("templateRoute", "departments-list");
            response.put("message", String.format(
                    "Hi %s, opening your departments list. Choose a department, then tap Manage subjects.%s",
                    displayName, buildDepartmentNameHint(departments)));
            return Optional.of(response);
        }

        boolean asksGenerateSubtasks = hasAny(compact,
                "generate subtask", "genarete subtask", "generate sub task", "subtask",
                "generate description", "lecture points", "supoints", "bullet points for lecture");
        if (asksGenerateSubtasks) {
            String generated = generateLectureTaskPlan(originalMessage);
            Map<String, Object> response = baseResponse();
            response.put("message", String.format(
                    "Hi %s, here is an AI-generated lecture plan with subtasks:\n%s\n\nDo you want me to open the scheduling form?",
                    displayName, generated));
            return Optional.of(response);
        }

        boolean asksSendMailToStudent = (compact.contains("send mail") || compact.contains("send email"))
                && (compact.contains("student") || compact.contains("students"));
        if (asksSendMailToStudent) {
            Map<String, Object> response = baseResponse();
            response.put("templateRoute", "students-list");
            response.put("message", String.format(
                    "Hi %s, opening student list so you can choose a student for communication. Tell me the student name and message, and I will prepare the mail request.",
                    displayName));
            return Optional.of(response);
        }

        boolean asksStudentCount = hasAny(compact, "how many student", "how many stuident", "student count",
                "student counts", "student coutns", "number of student", "total student", "students in institute");
        if (asksStudentCount && !compact.contains("department")) {
            int count = studentRepository.findAllByInstitutionId(institutionId).size();
            Map<String, Object> response = baseResponse();
            response.put("message", String.format(
                    "Hi %s, there are %d students in your institute. Do you want me to open the student list?",
                    displayName, count));
            return Optional.of(response);
        }

        boolean asksDepartmentCount = hasAny(compact, "how many department", "how many departmrnt", "department count",
                "departments count", "number of department", "total department");
        if (asksDepartmentCount) {
            int count = departmentRepository.findDepartMentsByInstituteId(institutionId).size();
            Map<String, Object> response = baseResponse();
            response.put("message", String.format(
                    "Hi %s, there are %d departments in your institute. Do you want me to open the departments list?",
                    displayName, count));
            return Optional.of(response);
        }

        boolean asksStudentsInDepartment = (hasAny(compact, "how many students in", "how many stuidents in", "students in")
                && hasAny(compact, "department", "departmrnt", "dept"));
        if (asksStudentsInDepartment) {
            List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institutionId);
            Department matched = findMatchingDepartmentUnambiguous(compact, departments);
            Map<String, Object> response = baseResponse();
            if (matched == null) {
                response.put("message", String.format(
                        "Hi %s, I could not identify the department name. Please ask like: how many students in CSE department.",
                        displayName));
            } else {
                int count = studentRepository.findAllByInstitutionIdAndDepartmentId(institutionId, matched.getId()).size();
                response.put("message", String.format(
                        "Hi %s, %s department has %d students. Do you want me to open the student list?",
                        displayName, matched.getName(), count));
            }
            return Optional.of(response);
        }

        boolean asksEventsThisWeek = (hasAny(compact, "event", "events", "evemt", "meeting"))
                && hasAny(compact, "this week", "current week", "in week", "week");
        if (asksEventsThisWeek) {
            LocalDate today = LocalDate.now();
            LocalDate start = today.with(DayOfWeek.MONDAY);
            LocalDate end = start.plusDays(6);
            List<MeetingEvent> events = meetingEventRepository.findAllByInstitutionIdAndDateRange(institutionId, start, end);
            Map<String, Object> response = baseResponse();
            response.put("message", String.format("Hi %s, there %s %d event%s scheduled this week. Do you want me to open the event calendar?",
                    displayName,
                    events.size() == 1 ? "is" : "are",
                    events.size(),
                    events.size() == 1 ? "" : "s"));
            return Optional.of(response);
        }

        boolean asksSupportNeeded = hasAny(compact,
                "any student want help", "student need help", "support required", "support needed",
                "latest support", "emergency support", "risk issue support");
        if (asksSupportNeeded) {
            List<EmergencySupport> supports = emergencySupportRepository.findAllByInstitutionId(institutionId);
            EmergencySupport latestOpen = supports.stream()
                    .filter(s -> s.getStatus() == null || !"CLOSED".equalsIgnoreCase(s.getStatus()))
                    .findFirst()
                    .orElse(null);
            Map<String, Object> response = baseResponse();
            response.put("templateRoute", "support-list");
            if (latestOpen == null) {
                response.put("message", String.format(
                        "Hi %s, there is no recent open support request right now. Do you want me to open the support list?",
                        displayName));
            } else {
                String studentName = latestOpen.getStudent() != null
                        ? ((latestOpen.getStudent().getFirstName() != null ? latestOpen.getStudent().getFirstName() : "Student")
                        + (latestOpen.getStudent().getLastName() != null ? " " + latestOpen.getStudent().getLastName() : ""))
                        : "Student";
                String location = latestOpen.getLocationAddress() != null && !latestOpen.getLocationAddress().isBlank()
                        ? latestOpen.getLocationAddress()
                        : "location not provided";
                response.put("message", String.format(
                        "Hi %s, latest support case is for %s at %s. Status is %s. Do you want me to open the support list?",
                        displayName, studentName.trim(), location, latestOpen.getStatus() != null ? latestOpen.getStatus() : "OPEN"));
            }
            return Optional.of(response);
        }

        return Optional.empty();
    }

    /**
     * When the LLM returns departments-list or department-academics, upgrade to a concrete department panel
     * if the user named one department unambiguously and the text is academics-related.
     */
    @SuppressWarnings("unchecked")
    public void enrichLlmResponseWithDepartmentAcademicsIfApplicable(Map<String, Object> response, String originalText) {
        if (originalText == null || originalText.isBlank() || response == null) {
            return;
        }
        String route = TemplateRouteNormalizer.normalize(String.valueOf(response.getOrDefault("templateRoute", "")));
        if (!"departments-list".equals(route) && !"department-academics".equals(route)) {
            return;
        }
        Long institutionId = securityContextUtils.getCurrentUserInstitutionId();
        String displayName = Optional.ofNullable(securityContextUtils.getCurrentUserDisplayName()).orElse("there");
        if (institutionId == null) {
            return;
        }
        String compact = originalText.trim().toLowerCase()
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (!indicatesDepartmentAcademicsIntent(compact)) {
            return;
        }
        List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institutionId);
        Department matched = findMatchingDepartmentUnambiguous(compact, departments);
        if (matched == null) {
            return;
        }

        Map<String, Object> action = (Map<String, Object>) response.get("action");
        if (action == null) {
            action = new HashMap<>();
            response.put("action", action);
        }
        Object existing = action.get("bindingData");
        if (existing instanceof Map<?, ?> eb && eb.get("departmentId") != null) {
            return;
        }

        Map<String, Object> binding = departmentAcademicsBinding(institutionId, matched);
        action.put("templateRoute", "department-academics");
        action.put("bindingData", binding);
        response.put("templateRoute", "department-academics");
        response.put("message", String.format(
                "Hi %s, opening Department Academics for %s — add subjects per class and assign teachers from this department.",
                displayName, matched.getName()));
    }

    private static Map<String, Object> departmentAcademicsBinding(Long institutionId, Department matched) {
        Map<String, Object> binding = new HashMap<>();
        binding.put("institutionId", institutionId);
        binding.put("departmentId", matched.getId());
        binding.put("departmentName", matched.getName());
        return binding;
    }

    private static boolean indicatesDepartmentAcademicsIntent(String compact) {
        return hasAny(compact,
                "department academic", "manage subject", "manage subjects", "subject teacher",
                "assign subject", "subjects for class", "add subject to class", "class subject",
                "subject for class", "courses for class", "add course", "course assign",
                "faculty for subject", "assign faculty", "who teaches", "subject setup",
                "open academics", "academics for", "hod subject", "department subject");
    }

    private static String buildDepartmentNameHint(List<Department> departments) {
        if (departments == null || departments.isEmpty()) {
            return "";
        }
        List<String> sample = departments.stream()
                .map(Department::getName)
                .filter(n -> n != null && !n.isBlank())
                .limit(4)
                .collect(Collectors.toList());
        if (sample.isEmpty()) {
            return "";
        }
        return " You can also say: manage subjects for " + sample.get(0) + ".";
    }

    /**
     * Picks a single best department or null if none / ambiguous tie at top score.
     */
    private Department findMatchingDepartmentUnambiguous(String compact, List<Department> departments) {
        if (departments == null || departments.isEmpty()) {
            return null;
        }
        String padded = " " + compact + " ";
        List<ScoredDepartment> scored = new ArrayList<>();
        for (Department department : departments) {
            int score = scoreDepartmentMatch(compact, padded, department);
            if (score > 0) {
                scored.add(new ScoredDepartment(department, score));
            }
        }
        if (scored.isEmpty()) {
            return null;
        }
        scored.sort((a, b) -> Integer.compare(b.score, a.score));
        int top = scored.get(0).score;
        List<Department> topDepts = scored.stream()
                .filter(s -> s.score == top)
                .map(s -> s.department)
                .distinct()
                .collect(Collectors.toList());
        return topDepts.size() == 1 ? topDepts.get(0) : null;
    }

    private static int scoreDepartmentMatch(String compact, String padded, Department department) {
        String name = department.getName() != null ? department.getName().toLowerCase().trim() : "";
        String code = department.getDepartmentCode() != null ? department.getDepartmentCode().toLowerCase().trim() : "";
        int score = 0;
        if (!name.isBlank() && compact.contains(name)) {
            score += 6;
        }
        if (!code.isBlank() && code.length() >= 2) {
            if (compact.contains(code)) {
                score += 5;
            }
            if (padded.contains(" " + code + " ")) {
                score += 2;
            }
        }
        if (!name.isBlank()) {
            String[] nameTokens = name.split("\\s+");
            int matched = 0;
            for (String token : nameTokens) {
                if (token.length() >= 2 && compact.contains(token)) {
                    matched++;
                }
            }
            if (nameTokens.length > 0 && matched == nameTokens.length) {
                score += 4;
            } else if (matched >= 2) {
                score += 2;
            } else if (matched == 1 && nameTokens.length > 2) {
                score += 1;
            }
        }
        return score;
    }

    private record ScoredDepartment(Department department, int score) {
    }

    private static Map<String, Object> baseResponse() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "");
        response.put("templateRoute", "");
        response.put("action", null);
        return response;
    }

    private static boolean hasAny(String text, String... phrases) {
        if (text == null || text.isBlank() || phrases == null) {
            return false;
        }
        for (String phrase : phrases) {
            if (phrase != null && !phrase.isBlank() && text.contains(phrase)) {
                return true;
            }
        }
        return false;
    }

    private String generateLectureTaskPlan(String userMessage) {
        String systemPrompt = """
                You are an academic planning assistant for an HOD.
                Generate concise actionable output for lecture/work planning.
                Return plain text only (no JSON), with:
                1) 1-line objective
                2) 5-8 subtasks as bullet points starting with "-"
                3) 3 short execution checkpoints.
                Keep it practical and ready to assign to teachers.
                """;
        String generated = groqApiService.chat(systemPrompt, userMessage != null ? userMessage : "");
        if (generated == null || generated.isBlank()) {
            return "- Define lecture objective and outcome\n"
                    + "- Break topic into teachable sections\n"
                    + "- Assign teacher, class, and time slot\n"
                    + "- Prepare study material and references\n"
                    + "- Add activity/assessment task\n"
                    + "- Review completion status with HOD checkpoints";
        }
        return generated.trim();
    }
}
