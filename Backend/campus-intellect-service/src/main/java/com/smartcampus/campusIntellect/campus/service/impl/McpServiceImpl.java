package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionFunnelResponse;
import com.smartcampus.campusIntellect.campus.dto.ApplicationDocumentResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.McpRequest;
import com.smartcampus.campusIntellect.campus.dto.McpResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentSearchRequest;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.ApplicationDocumentService;
import com.smartcampus.campusIntellect.campus.service.LetterTemplateService;
import com.smartcampus.campusIntellect.campus.service.McpService;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Implementation of {@link McpService}.
 *
 * <p>JSON-RPC by hand rather than through a framework: the protocol is four methods and an
 * envelope, and a dependency would be a larger thing to carry than the thing it carries.
 *
 * <p>Every tool answers twice over - once in text, for a client that reads, and once as an
 * HTML resource, for a client that renders. The text is not a caption on the card: a model
 * reading the result gets the figures in the text, and never has to parse the markup.
 */
@Service("campusMcpService")
public class McpServiceImpl implements McpService {

    private static final Logger logger = LogManager.getLogger(McpServiceImpl.class);

    /** The revision of the protocol this server speaks. */
    private static final String PROTOCOL_VERSION = "2024-11-05";

    private static final int INVALID_REQUEST = -32600;
    private static final int METHOD_NOT_FOUND = -32601;
    private static final int INVALID_PARAMS = -32602;
    private static final int INTERNAL_ERROR = -32603;

    /** The stages an application climbs, in the order it climbs them. */
    private static final List<String> STAGES = List.of(
            "ENQUIRY", "FORM_STARTED", "SUBMITTED", "DOCUMENTS_PENDING", "UNDER_VERIFICATION",
            "INTERVIEW_SCHEDULED", "MERIT_LIST", "OFFER_ISSUED", "OFFER_ACCEPTED", "FEE_PENDING",
            "ENROLLED", "CLOSED");

    private final AdmissionApplicationService applications;
    private final StudentService students;
    private final ApplicationDocumentService documents;
    private final LetterTemplateService templates;

    public McpServiceImpl(AdmissionApplicationService applications,
                          StudentService students,
                          ApplicationDocumentService documents,
                          LetterTemplateService templates) {
        this.applications = applications;
        this.students = students;
        this.documents = documents;
        this.templates = templates;
    }

    @Override
    public McpResponse handle(McpRequest request) {
        logger.info("Inside McpServiceImpl method handle for {}", request == null ? null : request.getMethod());

        if (request == null || !"2.0".equals(request.getJsonrpc()) || request.getMethod() == null) {
            return McpResponse.failed(request == null ? null : request.getId(), INVALID_REQUEST,
                    "A Model Context Protocol call is JSON-RPC 2.0 and names a method.");
        }

        /* A notification: no id, and the protocol says no answer. The official SDK sends
           notifications/initialized the moment the handshake completes, and a client that
           got an error object back would take the server for a broken one. */
        if (request.getId() == null && request.getMethod().startsWith("notifications/")) {
            logger.debug("Noted {}", request.getMethod());
            return null;
        }

        try {
            return switch (request.getMethod()) {
                case "initialize" -> McpResponse.of(request.getId(), initialize());
                case "ping" -> McpResponse.of(request.getId(), Map.of());
                case "tools/list" -> McpResponse.of(request.getId(), Map.of("tools", toolCatalogue()));
                case "tools/call" -> McpResponse.of(request.getId(), call(request.getParams()));
                default -> McpResponse.failed(request.getId(), METHOD_NOT_FOUND,
                        "This server does not implement " + request.getMethod() + ".");
            };

        } catch (IllegalArgumentException wrongArguments) {
            /* The caller's fault and the caller's to fix, so it is said plainly. */
            return McpResponse.failed(request.getId(), INVALID_PARAMS, wrongArguments.getMessage());

        } catch (CampusException refused) {
            return McpResponse.failed(request.getId(), INVALID_PARAMS, refused.getMessage());

        } catch (RuntimeException unexpected) {
            logger.error("A Model Context Protocol call failed: {}", request.getMethod(), unexpected);
            return McpResponse.failed(request.getId(), INTERNAL_ERROR,
                    "The tool could not be run.");
        }
    }

    /** What this server is and what it can do. */
    private Map<String, Object> initialize() {
        return Map.of(
                "protocolVersion", PROTOCOL_VERSION,
                "capabilities", Map.of("tools", Map.of("listChanged", false)),
                "serverInfo", Map.of(
                        "name", "campus-intellect",
                        "title", "Campus Intellect",
                        "version", "1.0.0"),
                "instructions", "Tools answer for the institute the access token belongs to. "
                        + "Each result carries a text answer and an HTML resource to render.");
    }

    // ---------------------------------------------------------------------
    // The catalogue
    // ---------------------------------------------------------------------

    private List<Map<String, Object>> toolCatalogue() {
        return List.of(
                tool("admissions_funnel",
                        "How an admissions intake is going",
                        "Counts the applications at each stage of one intake, or of every intake "
                                + "when none is named. Answers the question 'where is everybody?'.",
                        Map.of("cyclePublicId", property("string",
                                "The intake to count. Every intake when left out."))),

                tool("find_applications",
                        "Find admission applications",
                        "Lists applications, newest first, narrowed by stage or by a search over "
                                + "the application number. Use it to answer 'who is waiting on a "
                                + "decision' or 'which applications are at the offer stage'.",
                        Map.of(
                                "stage", property("string",
                                        "One stage, such as MERIT_LIST or OFFER_ISSUED."),
                                "search", property("string",
                                        "Part of an application number."),
                                "limit", property("integer",
                                        "How many to return. Ten when left out, fifty at most."))),

                tool("student_profile",
                        "Read a student's record",
                        "One student with their programme, batch, status and the documents on "
                                + "file, found by the code the institution gave them.",
                        Map.of("studentCode", property("string",
                                "The student's code, such as DIT-STU-0014.")),
                        List.of("studentCode")));
    }

    private Map<String, Object> tool(String name, String title, String description,
                                     Map<String, Object> properties) {
        return tool(name, title, description, properties, List.of());
    }

    private Map<String, Object> tool(String name, String title, String description,
                                     Map<String, Object> properties, List<String> required) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", required);

        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("name", name);
        tool.put("title", title);
        tool.put("description", description);
        tool.put("inputSchema", schema);
        return tool;
    }

    private Map<String, Object> property(String type, String description) {
        return Map.of("type", type, "description", description);
    }

    // ---------------------------------------------------------------------
    // Calling one
    // ---------------------------------------------------------------------

    private Map<String, Object> call(Map<String, Object> params) {
        if (params == null || !(params.get("name") instanceof String name)) {
            throw new IllegalArgumentException("A tools/call names the tool to call.");
        }

        Map<String, Object> arguments = params.get("arguments") instanceof Map<?, ?> given
                ? castArguments(given)
                : Map.of();

        return switch (name) {
            case "admissions_funnel" -> admissionsFunnel(arguments);
            case "find_applications" -> findApplications(arguments);
            case "student_profile" -> studentProfile(arguments);
            default -> throw new IllegalArgumentException("There is no tool called " + name + ".");
        };
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castArguments(Map<?, ?> given) {
        return (Map<String, Object>) given;
    }

    // ---- admissions_funnel --------------------------------------------------

    private Map<String, Object> admissionsFunnel(Map<String, Object> arguments) {
        String cyclePublicId = text(arguments, "cyclePublicId");
        AdmissionFunnelResponse funnel = applications.funnel(cyclePublicId);

        Map<String, Long> counted = new LinkedHashMap<>();
        for (AdmissionFunnelResponse.StageCount row : funnel.getStages()) {
            counted.put(row.getStage(), row.getApplications());
        }

        StringBuilder spoken = new StringBuilder();
        StringBuilder rows = new StringBuilder();
        StringBuilder programRows = new StringBuilder();
        for (String stage : STAGES) {
            long count = counted.getOrDefault(stage, 0L);
            programRows.append(programRows.length() == 0 ? "" : ", ")
                    .append(cells(inWords(stage), String.valueOf(count)));
            rows.append("<li class=\"").append(count == 0 ? "empty" : "filled").append("\">")
                    .append("<span class=\"count\">").append(count).append("</span>")
                    .append("<span class=\"label\">").append(escape(inWords(stage)))
                    .append("</span></li>");
            if (count > 0) {
                spoken.append(inWords(stage)).append(": ").append(count).append(". ");
            }
        }

        String intake = funnel.getCycleName() == null ? "every intake" : funnel.getCycleName();
        String text = String.format(
                "%s has %d applications: %d enrolled, %d closed. %s",
                intake, funnel.getTotal(), funnel.getEnrolled(), funnel.getClosed(),
                spoken.length() == 0 ? "Nothing is in progress." : spoken.toString().trim());

        Map<String, String> values = new LinkedHashMap<>();
        values.put("title", intake);
        values.put("subtitle", "Applications at each stage");
        values.put("stageRows", rows.toString());
        values.put("total", String.valueOf(funnel.getTotal()));
        values.put("enrolled", String.valueOf(funnel.getEnrolled()));
        values.put("closed", String.valueOf(funnel.getClosed()));

        Map<String, String> program = new LinkedHashMap<>();
        program.put("title", intake);
        program.put("totalRows", String.join(", ",
                kpi("Applications", String.valueOf(funnel.getTotal())),
                kpi("Enrolled", String.valueOf(funnel.getEnrolled())),
                kpi("Closed", String.valueOf(funnel.getClosed()))));
        program.put("stageRows", programRows.toString());

        return result(text, "ui://campus/admissions-funnel", render("mcp/funnel", values),
                openUi("funnel", program),
                Map.of("total", funnel.getTotal(), "enrolled", funnel.getEnrolled(),
                        "closed", funnel.getClosed(), "stages", counted));
    }

    // ---- find_applications --------------------------------------------------

    private Map<String, Object> findApplications(Map<String, Object> arguments) {
        String stage = text(arguments, "stage");
        String search = text(arguments, "search");
        int limit = Math.min(50, Math.max(1, number(arguments, "limit", 10)));

        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter(filterFor(stage, search));
        request.setOffset(0);
        request.setLimit(limit);
        request.setOrderBy("createdTime");
        request.setOrderDirection("DESC");

        List<AdmissionApplicationResponse> found =
                applications.search(request, null, null).getContent();

        StringBuilder rows = new StringBuilder();
        StringBuilder spoken = new StringBuilder();
        StringBuilder programRows = new StringBuilder();
        for (AdmissionApplicationResponse application : found) {
            programRows.append(programRows.length() == 0 ? "" : ", ").append(cells(
                    orDash(application.getApplicantName()),
                    application.getApplicationNumber(),
                    orDash(application.getProgramName()),
                    inWords(application.getStage().name())));
            rows.append("<tr><td>").append(escape(application.getApplicantName()))
                    .append("<span class=\"sub\">").append(escape(application.getApplicationNumber()))
                    .append("</span></td><td>")
                    .append(escape(orDash(application.getProgramName())))
                    .append("</td><td><span class=\"pill ").append(toneFor(application.getStage().name()))
                    .append("\">").append(escape(inWords(application.getStage().name())))
                    .append("</span></td><td>")
                    .append(application.getDecision() == null
                            ? "<span class=\"muted\">—</span>"
                            : escape(inWords(application.getDecision().name())))
                    .append("</td></tr>");

            spoken.append(application.getApplicantName()).append(" (")
                    .append(application.getApplicationNumber()).append(") at ")
                    .append(inWords(application.getStage().name())).append(". ");
        }

        if (found.isEmpty()) {
            rows.append("<tr><td colspan=\"4\" class=\"muted\">No application matches.</td></tr>");
        }

        String what = stage == null ? "applications" : inWords(stage) + " applications";
        String text = found.isEmpty()
                ? "No " + what + " match."
                : found.size() + " " + what + ". " + spoken.toString().trim();

        Map<String, String> values = new LinkedHashMap<>();
        values.put("title", found.size() + " " + what);
        values.put("subtitle", search == null ? "Newest first" : "Matching " + search);
        values.put("applicationRows", rows.toString());

        Map<String, String> program = new LinkedHashMap<>();
        program.put("title", values.get("title"));
        program.put("applicationRows", programRows.toString());

        return result(text, "ui://campus/applications", render("mcp/applications", values),
                openUi("applications", program), Map.of("count", found.size()));
    }

    private String filterFor(String stage, String search) {
        List<String> terms = new ArrayList<>();
        if (stage != null) {
            terms.add("stage==" + stage.toUpperCase(Locale.ENGLISH));
        }
        if (search != null) {
            terms.add("applicationNumber==*" + search + "*");
        }
        return terms.isEmpty() ? null : String.join(";", terms);
    }

    // ---- student_profile ----------------------------------------------------

    private Map<String, Object> studentProfile(Map<String, Object> arguments) {
        String code = text(arguments, "studentCode");
        if (code == null) {
            throw new IllegalArgumentException("studentCode is required.");
        }

        StudentSearchRequest request = new StudentSearchRequest();
        /* The directory's own search box, which matches a code as well as a name. The
           result is then checked, because "matches" is not "is". */
        request.setSearch(code);
        request.setPage(0);
        request.setSize(10);

        StudentResponse student = students.search(request).getContent().stream()
                .filter(row -> code.equalsIgnoreCase(row.getStudentCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No student here has the code " + code + "."));

        List<ApplicationDocumentResponse> onFile = documents.forStudent(student.getPublicId());

        StringBuilder facts = new StringBuilder();
        fact(facts, "Student code", student.getStudentCode());
        fact(facts, "Programme", orDash(student.getProgramName()));
        fact(facts, "Batch", orDash(student.getBatchName()));
        fact(facts, "Roll number", orDash(student.getRollNumber()));
        fact(facts, "Status", inWords(String.valueOf(student.getStatus())));
        fact(facts, "Admitted", String.valueOf(student.getAdmissionDate()));

        StringBuilder documentRows = new StringBuilder();
        int verified = 0;
        for (ApplicationDocumentResponse document : onFile) {
            String status = document.getVerificationStatus() == null
                    ? "Not produced" : inWords(document.getVerificationStatus().name());
            if (document.getVerificationStatus() != null
                    && "VERIFIED".equals(document.getVerificationStatus().name())) {
                verified++;
            }
            documentRows.append("<li><span>").append(escape(document.getLabel()))
                    .append("</span><span class=\"pill ")
                    .append(document.getVerificationStatus() == null ? "flat"
                            : toneFor(document.getVerificationStatus().name()))
                    .append("\">").append(escape(status)).append("</span></li>");
        }
        if (onFile.isEmpty()) {
            documentRows.append("<li><span>Nothing on file</span></li>");
        }

        String text = String.format(
                "%s, %s, is on %s in %s and is %s. %d of %d documents are verified.",
                student.getFullName(), student.getStudentCode(),
                orDash(student.getProgramName()), orDash(student.getBatchName()),
                inWords(String.valueOf(student.getStatus())).toLowerCase(Locale.ENGLISH),
                verified, onFile.size());

        Map<String, String> values = new LinkedHashMap<>();
        values.put("name", student.getFullName());
        values.put("subtitle", student.getStudentCode() + " · " + orDash(student.getProgramName()));
        values.put("factRows", facts.toString());
        values.put("documentRows", documentRows.toString());

        StringBuilder programDocuments = new StringBuilder();
        for (ApplicationDocumentResponse document : onFile) {
            programDocuments.append(programDocuments.length() == 0 ? "" : ", ").append(cells(
                    document.getLabel(),
                    document.getVerificationStatus() == null
                            ? "Not produced" : inWords(document.getVerificationStatus().name())));
        }

        Map<String, String> program = new LinkedHashMap<>();
        program.put("title", student.getFullName() + " · " + student.getStudentCode());
        program.put("figureRows", String.join(", ",
                kpi("Programme", orDash(student.getProgramName())),
                kpi("Status", inWords(String.valueOf(student.getStatus()))),
                kpi("Documents verified", verified + " / " + onFile.size())));
        program.put("documentRows", programDocuments.toString());

        return result(text, "ui://campus/student", render("mcp/student", values),
                openUi("student", program),
                Map.of("publicId", student.getPublicId(),
                        "documentsVerified", verified, "documentsOnFile", onFile.size()));
    }

    private void fact(StringBuilder facts, String label, String value) {
        facts.append("<dt>").append(escape(label)).append("</dt><dd>")
                .append(escape(value)).append("</dd>");
    }

    // ---------------------------------------------------------------------
    // Shaping a result
    // ---------------------------------------------------------------------

    /**
     * One tool result, in the shape the protocol defines.
     *
     * <p>Three parts: the text a reader or a model takes the answer from, an HTML resource a
     * client can render, and the figures themselves as structured content for a caller that
     * would rather compute than parse.
     */
    private Map<String, Object> result(String text, String uri, String html, String openUi,
                                       Map<String, Object> structured) {
        Map<String, Object> page = new LinkedHashMap<>();
        page.put("uri", uri);
        page.put("mimeType", "text/html");
        page.put("text", html);

        /* The same answer a second way. A client with a renderer of its own draws the
           OpenUI program and gets components it can style and interact with; one without
           falls back to the HTML, which needs nothing but a frame. Neither is a caption
           on the other: both carry the whole answer. */
        Map<String, Object> program = new LinkedHashMap<>();
        program.put("uri", uri + "+openui");
        program.put("mimeType", "application/vnd.openui");
        program.put("text", openUi);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("content", List.of(
                Map.of("type", "text", "text", text),
                Map.of("type", "resource", "resource", page),
                Map.of("type", "resource", "resource", program)));
        payload.put("structuredContent", structured);
        payload.put("isError", false);
        return payload;
    }

    /** An OpenUI program, from the template beside the card's HTML. */
    private String openUi(String template, Map<String, String> values) {
        return templates.renderFile("mcp/" + template + ".openui", values);
    }

    /** One row of an OpenUI Table, as the language wants it. */
    private String cells(String... values) {
        StringBuilder row = new StringBuilder("[");
        for (int index = 0; index < values.length; index++) {
            row.append(index == 0 ? "" : ", ").append('"').append(quote(values[index])).append('"');
        }
        return row.append(']').toString();
    }

    /** One KpiCards entry. */
    private String kpi(String label, String value) {
        return "{ label: \"" + quote(label) + "\", value: \"" + quote(value) + "\" }";
    }

    /** A value inside an OpenUI string literal. */
    private String quote(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** A card, with the stylesheet inside it so it renders anywhere. */
    private String render(String template, Map<String, String> values) {
        return "<style>" + templates.stylesheet("mcp/ui.css") + "</style>"
                + templates.render(template, values);
    }

    // ---------------------------------------------------------------------
    // Words and values
    // ---------------------------------------------------------------------

    private String text(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        if (!(value instanceof String given) || given.isBlank()) {
            return null;
        }
        return given.trim();
    }

    private int number(Map<String, Object> arguments, String name, int fallback) {
        Object value = arguments.get(name);
        if (value instanceof Number given) {
            return given.intValue();
        }
        if (value instanceof String given && given.matches("\\d+")) {
            return Integer.parseInt(given);
        }
        return fallback;
    }

    /** {@code OFFER_ISSUED} as "Offer issued". */
    private String inWords(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String words = value.replace('_', ' ').toLowerCase(Locale.ENGLISH);
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private String toneFor(String value) {
        return switch (value) {
            case "ENROLLED", "OFFER_ACCEPTED", "VERIFIED", "SELECTED" -> "ok";
            case "FEE_PENDING", "DOCUMENTS_PENDING", "RESUBMIT", "WAITLISTED" -> "warn";
            case "REJECTED", "CLOSED" -> "bad";
            default -> "flat";
        };
    }

    private String orDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private String escape(String value) {
        return value == null ? "" : value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
