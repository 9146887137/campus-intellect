package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AiSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentDashboardResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentDraftRequest;
import com.smartcampus.campusIntellect.campus.exception.AiUnavailableException;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.integration.AiPlatformIntegrationService;
import com.smartcampus.campusIntellect.campus.service.DepartmentAiService;
import com.smartcampus.campusIntellect.campus.service.DepartmentDashboardService;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Implementation of {@link DepartmentAiService}.
 *
 * <p>This service decides what the assistant is told; the prompt itself lives in the AI
 * platform, where it can be reworded without a release here. The split is deliberate: the facts
 * are this service's business because it owns the records, and the wording is somebody else's
 * because it is editorial.
 *
 * <p>What is sent is a handful of fields about one department the caller is already looking at -
 * its name, code, status, and the counts shown above it on the same screen. No names of people,
 * no student records, nothing from another institute.
 */
@Service("campusDepartmentAiService")
public class DepartmentAiServiceImpl implements DepartmentAiService {

    private static final Logger logger = LogManager.getLogger(DepartmentAiServiceImpl.class);

    private static final String READ_FAILED = "The suggestion could not be prepared.";

    private final DepartmentService departments;
    private final DepartmentDashboardService dashboards;
    private final AiPlatformIntegrationService ai;

    /** The prompt that writes a department description. Named, not numbered, so it travels. */
    @Value("${campus.ai.prompts.department-description:campus.department.description}")
    private String descriptionPrompt;

    /** The prompt that comments on a department's figures. */
    @Value("${campus.ai.prompts.department-briefing:campus.department.briefing}")
    private String briefingPrompt;

    public DepartmentAiServiceImpl(DepartmentService departments,
                                   DepartmentDashboardService dashboards,
                                   AiPlatformIntegrationService ai) {
        this.departments = departments;
        this.dashboards = dashboards;
        this.ai = ai;
    }

    @Override
    public AiSuggestionResponse describeDraft(DepartmentDraftRequest draft) {
        logger.info("Inside DepartmentAiServiceImpl method describeDraft for {}", draft.getName());
        try {
            String text = ai.complete(descriptionPrompt, factsOf(draft));
            return toSuggestion(text, descriptionPrompt);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to prepare a description for {}", draft.getName(), unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AiSuggestionResponse briefOnDepartment(String departmentPublicId) {
        logger.info("Inside DepartmentAiServiceImpl method briefOnDepartment for department {}",
                departmentPublicId);
        try {
            DepartmentDashboardResponse figures = dashboards.forDepartment(departmentPublicId);
            String text = ai.complete(briefingPrompt, figuresOf(figures));

            return toSuggestion(text, briefingPrompt);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to prepare a briefing for department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /**
     * What the assistant is told about a department.
     *
     * <p>A map of plain facts, not a sentence: the wording is the prompt's job, and a service
     * that writes prose here would be the second place to change when the wording changes.
     */
    private Map<String, Object> factsOf(DepartmentDraftRequest draft) {
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("name", draft.getName().trim());
        facts.put("code", nullToDash(draft.getCode()));
        facts.put("status", draft.getStatus() == null ? "ACTIVE" : draft.getStatus());
        facts.put("parent", nullToDash(draft.getParentDepartmentName()));
        facts.put("establishedYear", draft.getEstablishedYear() == null
                ? "unknown" : String.valueOf(draft.getEstablishedYear()));
        // What is already written is deliberately not sent: a suggestion should be a fresh
        // attempt at the name, not a rewrite of the text somebody is about to replace.
        facts.put("existing", "none");
        return facts;
    }

    /** The same, for the figures a briefing is about. */
    private Map<String, Object> figuresOf(DepartmentDashboardResponse figures) {
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("name", figures.getDepartment().getName());
        facts.put("staffActive", figures.getStaffActive());
        facts.put("staffTeaching", figures.getStaffTeaching());
        facts.put("programActive", figures.getProgramActive());
        facts.put("courseTotal", figures.getCourseTotal());
        facts.put("studentActive", figures.getStudentActive());
        facts.put("studentsPerTeacher", figures.getStudentsPerTeacher() == null
                ? "unknown" : String.valueOf(figures.getStudentsPerTeacher()));
        return facts;
    }

    private AiSuggestionResponse toSuggestion(String text, String promptName) {
        if (text == null || text.isBlank()) {
            throw new AiUnavailableException("The assistant returned nothing to use.");
        }

        AiSuggestionResponse suggestion = new AiSuggestionResponse();
        suggestion.setSuggestion(text);
        suggestion.setPromptName(promptName);
        suggestion.setGeneratedAt(LocalDateTime.now().toString());
        return suggestion;
    }

    /** An absent fact is said to be absent, so the model does not invent one. */
    private String nullToDash(String value) {
        return value == null || value.isBlank() ? "none" : value;
    }
}
