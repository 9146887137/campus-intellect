package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.StaffExpertiseResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceSummaryResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse.CourseOutcome;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse.SubjectLoad;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.exception.AiUnavailableException;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.integration.AiPlatformIntegrationService;
import com.smartcampus.campusIntellect.campus.service.StaffAiService;
import com.smartcampus.campusIntellect.campus.service.StaffPerformanceService;
import com.smartcampus.campusIntellect.campus.service.StaffService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Implementation of {@link StaffAiService}.
 *
 * <p>This service decides what the assistant is told; the prompt itself lives in the AI
 * platform, where it can be reworded without a release here. What is sent is a handful of
 * figures about one person the caller already has open - never a name from another record,
 * never a student, never anything from another institute.
 *
 * <p>The evidence is returned with the reading. An assessment somebody cannot check is a
 * verdict, and a verdict about a colleague is not something this product should hand out.
 */
@Service("campusStaffAiService")
public class StaffAiServiceImpl implements StaffAiService {

    private static final Logger logger = LogManager.getLogger(StaffAiServiceImpl.class);

    private static final String READ_FAILED = "The assessment could not be prepared.";
    private static final String SUMMARY_FAILED = "The performance summary could not be prepared.";

    /** The words the assistant may place somebody at, in order. */
    private static final List<String> LEVELS =
            List.of("EMERGING", "ESTABLISHED", "ADVANCED", "DISTINGUISHED");

    /** What comes back when the assistant answers in prose rather than in the shape asked for. */
    private static final String UNPLACED = "ESTABLISHED";

    private static final int MAX_LIST_ITEMS = 4;

    private final StaffService staff;
    private final StaffPerformanceService performance;
    private final AiPlatformIntegrationService ai;

    /** The prompt that reads a teaching record. Named, not numbered, so it travels. */
    @Value("${campus.ai.prompts.staff-expertise:campus.staff.expertise}")
    private String expertisePrompt;

    /** The prompt that writes the opening of a performance report. */
    @Value("${campus.ai.prompts.staff-performance-summary:campus.staff.performance.summary}")
    private String summaryPrompt;

    public StaffAiServiceImpl(StaffService staff,
                              StaffPerformanceService performance,
                              AiPlatformIntegrationService ai) {
        this.staff = staff;
        this.performance = performance;
        this.ai = ai;
    }

    @Override
    @Transactional(readOnly = true)
    public StaffExpertiseResponse assessExpertise(String staffPublicId) {
        logger.info("Inside StaffAiServiceImpl method assessExpertise for staff {}", staffPublicId);
        try {
            StaffResponse member = staff.findByPublicId(staffPublicId);
            StaffPerformanceResponse figures = performance.forStaff(staffPublicId);

            String text = ai.complete(expertisePrompt, factsOf(member, figures));

            return toExpertise(staffPublicId, text, figures, member);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to assess the expertise of staff {}", staffPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public StaffPerformanceSummaryResponse summarisePerformance(String staffPublicId) {
        logger.info("Inside StaffAiServiceImpl method summarisePerformance for staff {}",
                staffPublicId);
        try {
            StaffResponse member = staff.findByPublicId(staffPublicId);
            StaffPerformanceResponse figures = performance.forStaff(staffPublicId);

            String text = ai.complete(summaryPrompt, summaryFactsOf(member, figures));

            return toSummary(staffPublicId, text, figures, member);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to summarise the performance of staff {}",
                    staffPublicId, unexpected);
            throw new CampusDataAccessException(SUMMARY_FAILED, unexpected);
        }
    }

    /**
     * What the assistant is told for a summary.
     *
     * <p>The same figures the performance tab draws, and the register's own counts as well -
     * a report that talks about teaching without saying how many classes were actually held
     * is talking about a timetable.
     *
     * <p>No name. The prompt is asked to write about the work, and a name in the facts is a
     * name the model can put in a sentence a reader will then quote elsewhere.
     */
    private Map<String, Object> summaryFactsOf(StaffResponse member,
                                               StaffPerformanceResponse figures) {
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("designation", nullToUnknown(member.getDesignation()));
        facts.put("department", nullToUnknown(member.getDepartmentName()));
        facts.put("yearsOfService", yearsOf(member));
        facts.put("subjects", subjectsIn(figures));
        facts.put("weeklyTeachingHours", weeklyHoursIn(figures));
        facts.put("classesTaken", classesIn(figures));
        facts.put("studentAttendance", attendanceIn(figures));
        facts.put("results", resultsIn(figures));
        facts.put("studentRating", ratingIn(figures));
        return facts;
    }

    private String classesIn(StaffPerformanceResponse figures) {
        StaffPerformanceResponse.SessionSummary sessions = figures.getSessions();
        if (sessions == null || sessions.getSessionsTaken() == 0) {
            return "none recorded";
        }
        return String.valueOf(sessions.getSessionsTaken());
    }

    private String attendanceIn(StaffPerformanceResponse figures) {
        StaffPerformanceResponse.SessionSummary sessions = figures.getSessions();
        if (sessions == null || sessions.getAttendancePercentage() == null) {
            return "not recorded";
        }
        return sessions.getAttendancePercentage() + "%";
    }

    /**
     * The assistant's answer, read into the parts a report places separately.
     *
     * <p>Five labelled lines are asked for. A model that writes something else still produces
     * a usable summary, because the whole answer stands in for the first line rather than the
     * request failing: a summary is an extra, and losing its shape should not lose its
     * content.
     */
    private StaffPerformanceSummaryResponse toSummary(String staffPublicId, String text,
                                                      StaffPerformanceResponse figures,
                                                      StaffResponse member) {
        if (text == null || text.isBlank()) {
            throw new AiUnavailableException("The assistant returned nothing to use.");
        }

        Map<String, String> sections = sectionsIn(text);

        StaffPerformanceSummaryResponse summary = new StaffPerformanceSummaryResponse();
        summary.setStaffPublicId(staffPublicId);
        summary.setSummary(sectionOr(sections, "summary", text.strip()));
        summary.setTeaching(sections.get("teaching"));
        summary.setStudents(sections.get("students"));
        summary.setResults(sections.get("results"));
        summary.setRecommendation(sections.get("recommendation"));
        summary.setEvidence(evidenceOf(figures, member));
        summary.setGeneratedAt(LocalDateTime.now());
        summary.setPromptName(summaryPrompt);
        return summary;
    }

    /** A labelled line, or what to say instead when the assistant did not label it. */
    private String sectionOr(Map<String, String> sections, String label, String fallback) {
        String value = sections.get(label);
        return value == null || value.isBlank() ? fallback : value;
    }

    /**
     * What the assistant is told.
     *
     * <p>Plain facts, not a sentence: the wording is the prompt's job, and a service that
     * writes prose here would be the second place to change when the wording changes.
     */
    private Map<String, Object> factsOf(StaffResponse member, StaffPerformanceResponse figures) {
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("designation", nullToUnknown(member.getDesignation()));
        facts.put("qualification", nullToUnknown(member.getHighestQualification()));
        facts.put("specialisation", nullToUnknown(member.getSpecialization()));
        facts.put("yearsOfService", yearsOf(member));
        facts.put("priorExperienceMonths", member.getPriorExperienceMonths() == null
                ? 0 : member.getPriorExperienceMonths());
        facts.put("department", nullToUnknown(member.getDepartmentName()));

        facts.put("subjects", subjectsIn(figures));
        facts.put("results", resultsIn(figures));
        facts.put("studentRating", ratingIn(figures));
        facts.put("weeklyTeachingHours", weeklyHoursIn(figures));
        facts.put("levels", String.join(", ", LEVELS));
        return facts;
    }

    private String subjectsIn(StaffPerformanceResponse figures) {
        if (figures.getSubjects() == null || figures.getSubjects().isEmpty()) {
            return "none recorded";
        }
        return figures.getSubjects().stream()
                .map(subject -> subject.getCourseTitle() + " (" + subject.getHoursPerWeek() + "h/wk)")
                .collect(Collectors.joining("; "));
    }

    private String resultsIn(StaffPerformanceResponse figures) {
        if (figures.getOutcomes() == null || figures.getOutcomes().isEmpty()) {
            return "no published results";
        }
        return figures.getOutcomes().stream()
                .map(this::outcomeText)
                .collect(Collectors.joining("; "));
    }

    private String outcomeText(CourseOutcome outcome) {
        return outcome.getCourseCode()
                + ": " + outcome.getResults() + " marks"
                + ", pass " + nullToUnknown(text(outcome.getPassPercentage())) + "%"
                + ", average " + nullToUnknown(text(outcome.getAveragePercentage())) + "%";
    }

    private String ratingIn(StaffPerformanceResponse figures) {
        StaffPerformanceResponse.Rating rating = figures.getRating();
        if (rating == null || rating.getResponses() == 0) {
            return "no student feedback yet";
        }
        return rating.getOverall() + " out of 5 from " + rating.getResponses() + " students"
                + " (clarity " + rating.getClarity()
                + ", engagement " + rating.getEngagement()
                + ", fairness " + rating.getFairness()
                + ", availability " + rating.getAvailability() + ")";
    }

    private String weeklyHoursIn(StaffPerformanceResponse figures) {
        if (figures.getWeeklyLoad() == null) {
            return "0";
        }
        double hours = figures.getWeeklyLoad().stream()
                .mapToDouble(StaffPerformanceResponse.WeeklyLoad::getHours)
                .sum();
        return String.valueOf(Math.round(hours * 10.0) / 10.0);
    }

    /**
     * The assistant's answer, read into the shape the screen expects.
     *
     * <p>Four lines are asked for - a level, a headline, strengths, areas to develop - and the
     * answer is read line by line. A model that writes something else still produces a usable
     * headline rather than an error, because an assessment is an extra and losing its shape
     * should not lose its content.
     */
    private StaffExpertiseResponse toExpertise(String staffPublicId, String text,
                                               StaffPerformanceResponse figures,
                                               StaffResponse member) {
        if (text == null || text.isBlank()) {
            throw new AiUnavailableException("The assistant returned nothing to use.");
        }

        Map<String, String> sections = sectionsIn(text);

        StaffExpertiseResponse expertise = new StaffExpertiseResponse();
        expertise.setStaffPublicId(staffPublicId);
        expertise.setLevel(levelIn(sections.get("level")));
        expertise.setHeadline(headlineIn(sections, text));
        expertise.setStrengths(itemsIn(sections.get("strengths")));
        expertise.setDevelopment(itemsIn(sections.get("development")));
        expertise.setEvidence(evidenceOf(figures, member));
        expertise.setPromptName(expertisePrompt);
        return expertise;
    }

    /** The answer split on its "label: value" lines, lower-cased so the match is forgiving. */
    private Map<String, String> sectionsIn(String text) {
        Map<String, String> sections = new LinkedHashMap<>();
        for (String line : text.split("\\r?\\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                sections.put(line.substring(0, colon).trim().toLowerCase(), line.substring(colon + 1).trim());
            }
        }
        return sections;
    }

    /** One of the four words, or the middle one when the assistant used its own. */
    private String levelIn(String value) {
        if (value == null) {
            return UNPLACED;
        }
        String upper = value.trim().toUpperCase();
        return LEVELS.stream().filter(upper::contains).findFirst().orElse(UNPLACED);
    }

    private String headlineIn(Map<String, String> sections, String text) {
        String headline = sections.get("headline");
        if (headline != null && !headline.isBlank()) {
            return headline;
        }
        // No labelled headline: the first sentence of whatever came back says the most.
        return text.strip().split("\\r?\\n")[0].trim();
    }

    /** A comma or semicolon separated line as a short list, capped so a card stays a card. */
    private List<String> itemsIn(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split("[;,]"))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .limit(MAX_LIST_ITEMS)
                .toList();
    }

    /**
     * The figures the reading rests on, in the reader's words.
     *
     * <p>Built here rather than taken from the model: evidence the model wrote would be
     * evidence the model could invent, and the whole point of showing it is that it comes from
     * the same rows the rest of the page does.
     */
    private List<String> evidenceOf(StaffPerformanceResponse figures, StaffResponse member) {
        List<String> evidence = new ArrayList<>();

        if (member.getHighestQualification() != null) {
            evidence.add(member.getHighestQualification()
                    + (member.getSpecialization() == null ? "" : " in " + member.getSpecialization()));
        }

        StaffPerformanceResponse.Rating rating = figures.getRating();
        if (rating != null && rating.getResponses() > 0) {
            evidence.add(rating.getOverall() + "/5 from " + rating.getResponses() + " students");
        }

        if (figures.getSubjects() != null && !figures.getSubjects().isEmpty()) {
            evidence.add(figures.getSubjects().size() + " courses, "
                    + totalHours(figures) + "h a week");
        }

        if (figures.getOutcomes() != null && !figures.getOutcomes().isEmpty()) {
            CourseOutcome best = figures.getOutcomes().get(0);
            evidence.add(best.getCourseCode() + " pass rate "
                    + nullToUnknown(text(best.getPassPercentage())) + "%");
        }
        return evidence;
    }

    private double totalHours(StaffPerformanceResponse figures) {
        double hours = figures.getSubjects().stream()
                .mapToDouble(SubjectLoad::getHoursPerWeek)
                .sum();
        return Math.round(hours * 10.0) / 10.0;
    }

    private String text(Double value) {
        return value == null ? null : String.valueOf(value);
    }

    /** An absent fact is said to be absent, so the model does not invent one. */
    private String nullToUnknown(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }

    /** Years since they joined, which is what a reader means by experience here. */
    private long yearsOf(StaffResponse member) {
        if (member.getJoiningDate() == null) {
            return 0;
        }
        return java.time.temporal.ChronoUnit.YEARS.between(
                member.getJoiningDate(), java.time.LocalDate.now());
    }
}
