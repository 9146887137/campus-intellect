package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceSummaryResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.exception.AiUnavailableException;
import com.smartcampus.campusIntellect.campus.integration.AiPlatformIntegrationService;
import com.smartcampus.campusIntellect.campus.service.StaffPerformanceService;
import com.smartcampus.campusIntellect.campus.service.StaffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link StaffAiServiceImpl}.
 *
 * <p>What matters here is what the service does with an answer it did not write. A model can
 * reword, relabel or ignore the shape it was asked for, and none of that should reach a reader
 * as an error or - worse - as an invented figure. So: the labelled answer is read into its
 * parts, an unlabelled one still produces a summary, and the evidence is the institution's own
 * figures whatever the model said.
 */
@ExtendWith(MockitoExtension.class)
class StaffAiServiceImplTest {

    private static final String STAFF_PUBLIC_ID = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y";

    @Mock
    private StaffService staff;

    @Mock
    private StaffPerformanceService performance;

    @Mock
    private AiPlatformIntegrationService ai;

    private StaffAiServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StaffAiServiceImpl(staff, performance, ai);
        ReflectionTestUtils.setField(service, "summaryPrompt", "campus.staff.performance.summary");
        ReflectionTestUtils.setField(service, "expertisePrompt", "campus.staff.expertise");
    }

    // ---- What the record and the figures look like --------------------------

    private StaffResponse member() {
        StaffResponse member = new StaffResponse();
        member.setPublicId(STAFF_PUBLIC_ID);
        member.setDesignation("Assistant Professor");
        member.setDepartmentName("Artificial Intelligence");
        member.setHighestQualification("PHD");
        member.setSpecialization("Machine Learning");
        member.setJoiningDate(LocalDate.now().minusYears(3));
        return member;
    }

    private StaffPerformanceResponse figures() {
        StaffPerformanceResponse figures = new StaffPerformanceResponse();

        StaffPerformanceResponse.Rating rating = new StaffPerformanceResponse.Rating();
        rating.setResponses(8);
        rating.setOverall(4.4);
        rating.setClarity(4.5);
        rating.setEngagement(4.4);
        rating.setFairness(4.5);
        rating.setAvailability(4.3);
        figures.setRating(rating);

        StaffPerformanceResponse.SubjectLoad subject = new StaffPerformanceResponse.SubjectLoad();
        subject.setCourseCode("DEMO-NLP32");
        subject.setCourseTitle("Natural Language Processing");
        subject.setHoursPerWeek(4.0);
        figures.setSubjects(List.of(subject));

        StaffPerformanceResponse.CourseOutcome outcome =
                new StaffPerformanceResponse.CourseOutcome();
        outcome.setCourseCode("DEMO-NLP32");
        outcome.setCourseTitle("Natural Language Processing");
        outcome.setResults(12);
        outcome.setPassPercentage(100.0);
        outcome.setAveragePercentage(66.7);
        figures.setOutcomes(List.of(outcome));

        StaffPerformanceResponse.SessionSummary sessions =
                new StaffPerformanceResponse.SessionSummary();
        sessions.setSessionsTaken(24);
        sessions.setAttendancePercentage(86.0);
        figures.setSessions(sessions);

        figures.setWeeklyLoad(List.of());
        return figures;
    }

    private void givenTheAssistantAnswers(String text) {
        when(staff.findByPublicId(STAFF_PUBLIC_ID)).thenReturn(member());
        when(performance.forStaff(STAFF_PUBLIC_ID)).thenReturn(figures());
        when(ai.complete(anyString(), any())).thenReturn(text);
    }

    // ---- The tests ----------------------------------------------------------

    @Test
    @DisplayName("reads the five labelled lines into the parts a report places separately")
    void readsTheLabelledAnswer() {
        givenTheAssistantAnswers("""
                Summary: A steady term. Teaching is light but well received.
                Teaching: One course, four hours a week, spread over two days.
                Students: Eight students rated the teaching 4.4 out of 5.
                Results: Every student who sat the paper passed it.
                Recommendation: Take on a second course next term.
                """);

        StaffPerformanceSummaryResponse written = service.summarisePerformance(STAFF_PUBLIC_ID);

        assertThat(written.getSummary()).isEqualTo("A steady term. Teaching is light but well received.");
        assertThat(written.getTeaching()).isEqualTo("One course, four hours a week, spread over two days.");
        assertThat(written.getStudents()).isEqualTo("Eight students rated the teaching 4.4 out of 5.");
        assertThat(written.getResults()).isEqualTo("Every student who sat the paper passed it.");
        assertThat(written.getRecommendation()).isEqualTo("Take on a second course next term.");
        assertThat(written.getPromptName()).isEqualTo("campus.staff.performance.summary");
        assertThat(written.getGeneratedAt()).isNotNull();
    }

    @Test
    @DisplayName("still produces a summary when the assistant ignores the labels")
    void survivesAnUnlabelledAnswer() {
        givenTheAssistantAnswers("A quiet term with good feedback and no failures.");

        StaffPerformanceSummaryResponse written = service.summarisePerformance(STAFF_PUBLIC_ID);

        assertThat(written.getSummary()).isEqualTo("A quiet term with good feedback and no failures.");
        assertThat(written.getTeaching()).isNull();
        assertThat(written.getRecommendation()).isNull();
    }

    @Test
    @DisplayName("builds the evidence from the records, not from what the model wrote")
    void evidenceComesFromTheRecords() {
        givenTheAssistantAnswers("Summary: Invented figures: 99% pass, 6 courses, 5/5 from 400 students.");

        StaffPerformanceSummaryResponse written = service.summarisePerformance(STAFF_PUBLIC_ID);

        assertThat(written.getEvidence())
                .contains("PHD in Machine Learning")
                .contains("4.4/5 from 8 students")
                .contains("1 courses, 4.0h a week")
                .contains("DEMO-NLP32 pass rate 100.0%");
    }

    @Test
    @DisplayName("sends the register's own counts, so the report is not written from a timetable")
    void sendsWhatTheRegisterHolds() {
        givenTheAssistantAnswers("Summary: Fine.");

        service.summarisePerformance(STAFF_PUBLIC_ID);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> facts = ArgumentCaptor.forClass(Map.class);
        org.mockito.Mockito.verify(ai).complete(anyString(), facts.capture());

        assertThat(facts.getValue())
                .containsEntry("classesTaken", "24")
                .containsEntry("studentAttendance", "86.0%")
                .containsEntry("department", "Artificial Intelligence");

        // Nobody's name is sent: the reader already knows whose record they opened.
        assertThat(facts.getValue()).doesNotContainKey("name");
        assertThat(facts.getValue()).doesNotContainKey("fullName");
    }

    @Test
    @DisplayName("says the assistant is unavailable rather than returning an empty summary")
    void refusesAnEmptyAnswer() {
        givenTheAssistantAnswers("   ");

        assertThatThrownBy(() -> service.summarisePerformance(STAFF_PUBLIC_ID))
                .isInstanceOf(AiUnavailableException.class);
    }
}
